package com.riskhan.yummy_pos._bk.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.AddOrderLineRequest;
import com.riskhan.yummy_pos._bk.dto.request.ApproverRequest;
import com.riskhan.yummy_pos._bk.dto.request.CancelOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.CreateOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.DeliveryStatusRequest;
import com.riskhan.yummy_pos._bk.dto.request.OrderDetails;
import com.riskhan.yummy_pos._bk.dto.request.UpdateOrderLineRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.VoidLineRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.dto.response.OrderSummaryResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.SettingsResponse;
import com.riskhan.yummy_pos._bk.entity.DiningTable;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.ApprovalType;
import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.OrderMapper;
import com.riskhan.yummy_pos._bk.repository.DiningTableRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.OrderNumberRepository;
import com.riskhan.yummy_pos._bk.repository.OrderRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.ApprovalService;
import com.riskhan.yummy_pos._bk.service.KitchenService;
import com.riskhan.yummy_pos._bk.service.OrderService;
import com.riskhan.yummy_pos._bk.service.SettingService;
import com.riskhan.yummy_pos._bk.util.BusinessTime;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

	private static final int PAGE_SIZE = 25;
	private static final int MAX_QUANTITY = 999;

	private final OrderRepository orderRepository;
	private final OrderNumberRepository orderNumberRepository;
	private final DiningTableRepository tableRepository;
	private final MenuItemRepository menuItemRepository;
	private final UserRepository userRepository;
	private final OrderAccess orderAccess;
	private final KitchenService kitchenService;
	private final ApprovalService approvalService;
	private final SettingService settingService;
	private final OrderMapper orderMapper;

	@Override
	@Transactional(readOnly = true)
	public PageResponse<OrderSummaryResponse> search(OrderStatus status, OrderType type, LocalDate from,
			LocalDate to, String search, int page) {
		int dayStart = settingService.find().dayStartHour();
		return PageResponse.of(orderRepository.search(status, type,
				from == null ? null : BusinessTime.startOf(from, dayStart),
				to == null ? null : BusinessTime.startOf(to.plusDays(1), dayStart),
				TextUtil.trimToNull(search), PageRequest.of(Math.max(page, 0), PAGE_SIZE)),
				orderMapper::toSummary);
	}

	@Override
	@Transactional(readOnly = true)
	public OrderResponse findById(Long id) {
		return orderAccess.respond(orderRepository.findById(id).orElseThrow(orderAccess::notFound));
	}

	@Override
	@Transactional
	public OrderResponse create(CreateOrderRequest request, Long userId) {
		SettingsResponse settings = settingService.find();
		Order order = new Order();
		order.setType(request.type());
		if (request.type() == OrderType.DELIVERY) {
			order.setDeliveryStatus(DeliveryStatus.PENDING);
			order.setDeliveryCharge(settings.deliveryCharge());
		}
		applyDetails(order, request);
		order.setCreatedBy(userRepository.getReferenceById(userId));
		order.setCreatedAt(Instant.now());
		LocalDate today = BusinessTime.businessDate(order.getCreatedAt(), settings.dayStartHour());
		order.setOrderNo("%s-%03d".formatted(DateTimeFormatter.BASIC_ISO_DATE.format(today),
				orderNumberRepository.next(today)));
		orderRepository.save(order);
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse update(Long id, UpdateOrderRequest request) {
		Order order = orderAccess.findOpenForUpdate(id);
		if (order.getVersion() != request.version()) {
			throw new ConflictException(ErrorCode.CONFLICT, "This order was changed on another screen. Try again.");
		}
		applyDetails(order, request);
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse addLine(Long id, AddOrderLineRequest request) {
		Order order = orderAccess.findOpenForUpdate(id);
		MenuItem item = menuItemRepository.findById(request.menuItemId())
				.orElseThrow(() -> new NotFoundException("Menu item not found."));
		if (!item.isActive() || !item.getCategory().isActive()) {
			throw new ConflictException(ErrorCode.CONFLICT, item.getName() + " is not on sale now.");
		}
		String note = TextUtil.trimToNull(request.note());
		OrderLine line = order.getLines(LineStatus.NEW).stream()
				.filter(existing -> existing.getMenuItem().getId().equals(item.getId())
						&& existing.getUnitPrice().compareTo(item.getPrice()) == 0
						&& Objects.equals(existing.getNote(), note))
				.findFirst().orElseGet(() -> newLine(order, item, note));
		if (line.getQuantity() + request.quantity() > MAX_QUANTITY) {
			throw new InvalidInputException("quantity", "Use at most " + MAX_QUANTITY + ".");
		}
		line.setQuantity(line.getQuantity() + request.quantity());
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse updateLine(Long id, Long lineId, UpdateOrderLineRequest request) {
		Order order = orderAccess.findOpenForUpdate(id);
		OrderLine line = findNewLine(order, lineId);
		line.setQuantity(request.quantity());
		line.setNote(TextUtil.trimToNull(request.note()));
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse removeLine(Long id, Long lineId) {
		Order order = orderAccess.findOpenForUpdate(id);
		order.getLines().remove(findNewLine(order, lineId));
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse send(Long id, Long userId) {
		Order order = orderAccess.findOpenForUpdate(id);
		if (order.getLines(LineStatus.NEW).isEmpty()) {
			throw new ConflictException(ErrorCode.CONFLICT, "There are no new items to send.");
		}
		kitchenService.sendNewLines(order, userId);
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse voidLine(Long id, Long lineId, VoidLineRequest request, AuthUser user) {
		Order order = orderAccess.findOpenForUpdate(id);
		OrderLine line = orderAccess.findLine(order, lineId);
		if (line.getStatus() != LineStatus.SENT) {
			throw new ConflictException(ErrorCode.CONFLICT, "Only items sent to the kitchen can be voided.");
		}
		voidSentLines(order, List.of(line), line, request.reason().trim(), request.prepared(), user,
				request.approver());
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse updateDeliveryStatus(Long id, DeliveryStatusRequest request) {
		Order order = orderAccess.findForUpdate(id);
		if (order.getType() != OrderType.DELIVERY) {
			throw new ConflictException(ErrorCode.CONFLICT, "This is not a delivery order.");
		}
		// Customers may pay before or on delivery, so a paid order can still change here.
		if (order.getStatus() != OrderStatus.OPEN && order.getStatus() != OrderStatus.PAID) {
			throw orderAccess.notOpen(order);
		}
		order.setDeliveryStatus(request.status());
		return orderAccess.respond(order);
	}

	@Override
	@Transactional
	public OrderResponse cancel(Long id, CancelOrderRequest request, AuthUser user) {
		Order order = orderAccess.findOpenForUpdate(id);
		String reason = request.reason().trim();
		List<OrderLine> sentLines = order.getLines(LineStatus.SENT);
		if (!sentLines.isEmpty()) {
			if (request.prepared() == null) {
				throw new InvalidInputException("prepared", "Select whether the food was already made.");
			}
			voidSentLines(order, sentLines, null, reason, request.prepared(), user, request.approver());
		}
		order.setStatus(OrderStatus.CANCELLED);
		order.setCancelReason(reason);
		order.setCancelledBy(userRepository.getReferenceById(user.id()));
		order.setCancelledAt(Instant.now());
		// The total is not recalculated: it stays as the value of the cancelled order.
		return orderAccess.respond(order);
	}

	private void voidSentLines(Order order, List<OrderLine> lines, OrderLine onlyLine, String reason,
			boolean prepared, AuthUser user, ApproverRequest approver) {
		approvalService.require(ApprovalType.VOID_LINE, order, onlyLine, null, user, approver,
				"This was already sent to the kitchen, so a manager must allow it.");
		kitchenService.voidLines(order, lines, reason, prepared, user.id());
	}

	private void applyDetails(Order order, OrderDetails details) {
		boolean delivery = order.getType() == OrderType.DELIVERY;
		if (order.getType() == OrderType.DINE_IN) {
			moveToTable(order, details.tableId());
		}
		order.setCustomerName(
				delivery ? require("customerName", details.customerName()) : TextUtil.trimToNull(details.customerName()));
		order.setCustomerPhone(delivery ? require("customerPhone", details.customerPhone())
				: TextUtil.trimToNull(details.customerPhone()));
		order.setCustomerAddress(delivery ? require("customerAddress", details.customerAddress()) : null);
		if (delivery && details.deliveryCharge() != null) {
			order.setDeliveryCharge(details.deliveryCharge());
		}
	}

	private void moveToTable(Order order, Long tableId) {
		if (tableId == null) {
			throw new InvalidInputException("tableId", "Select a table.");
		}
		if (order.getTable() != null && order.getTable().getId().equals(tableId)) {
			return;
		}
		DiningTable table = tableRepository.findByIdForUpdate(tableId)
				.orElseThrow(() -> new InvalidInputException("tableId", "This table does not exist."));
		if (!table.isActive()) {
			throw new InvalidInputException("tableId", table.getName() + " is not in use.");
		}
		if (orderRepository.existsOpenOnTable(tableId)) {
			throw new ConflictException(ErrorCode.TABLE_OCCUPIED, table.getName() + " already has an open order.");
		}
		order.setTable(table);
	}

	private String require(String field, String text) {
		String value = TextUtil.trimToNull(text);
		if (value == null) {
			throw new InvalidInputException(field, "This is needed for a delivery.");
		}
		return value;
	}

	private OrderLine newLine(Order order, MenuItem item, String note) {
		OrderLine line = new OrderLine();
		line.setOrder(order);
		line.setMenuItem(item);
		line.setItemName(item.getName());
		line.setUnitPrice(item.getPrice());
		line.setNote(note);
		order.getLines().add(line);
		return line;
	}

	private OrderLine findNewLine(Order order, Long lineId) {
		OrderLine line = orderAccess.findLine(order, lineId);
		if (line.getStatus() != LineStatus.NEW) {
			throw new ConflictException(ErrorCode.CONFLICT, "This item was already sent to the kitchen.");
		}
		return line;
	}

}
