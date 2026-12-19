package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.AddOrderLineRequest;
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
import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.DiningTable;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.OrderLineIngredient;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.exception.ApprovalRequiredException;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.OrderMapper;
import com.riskhan.yummy_pos._bk.repository.DiningTableRepository;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.OrderLineIngredientRepository;
import com.riskhan.yummy_pos._bk.repository.OrderNumberRepository;
import com.riskhan.yummy_pos._bk.repository.OrderRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.OrderService;
import com.riskhan.yummy_pos._bk.service.StockService;
import com.riskhan.yummy_pos._bk.util.BusinessTime;
import com.riskhan.yummy_pos._bk.util.OrderCalculator;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

	private static final int PAGE_SIZE = 25;
	private static final int MAX_QUANTITY = 999;

	private final OrderRepository orderRepository;
	private final OrderNumberRepository orderNumberRepository;
	private final OrderLineIngredientRepository usageRepository;
	private final DiningTableRepository tableRepository;
	private final MenuItemRepository menuItemRepository;
	private final RecipeLineRepository recipeLineRepository;
	private final IngredientRepository ingredientRepository;
	private final UserRepository userRepository;
	private final StockService stockService;
	private final OrderMapper orderMapper;

	@Override
	@Transactional(readOnly = true)
	public PageResponse<OrderSummaryResponse> search(OrderStatus status, OrderType type, LocalDate from,
			LocalDate to, String search, int page) {
		return PageResponse.of(orderRepository.search(status, type,
				from == null ? null : BusinessTime.startOf(from),
				to == null ? null : BusinessTime.startOf(to.plusDays(1)),
				TextUtil.trimToNull(search), PageRequest.of(Math.max(page, 0), PAGE_SIZE)),
				orderMapper::toSummary);
	}

	@Override
	@Transactional(readOnly = true)
	public OrderResponse findById(Long id) {
		Order order = orderRepository.findById(id).orElseThrow(this::orderNotFound);
		return orderMapper.toResponse(order, findShortages(order));
	}

	@Override
	@Transactional
	public OrderResponse create(CreateOrderRequest request, Long userId) {
		Order order = new Order();
		order.setType(request.type());
		applyDetails(order, request);
		if (request.type() == OrderType.DELIVERY) {
			order.setDeliveryStatus(DeliveryStatus.PENDING);
		}
		order.setCreatedBy(userRepository.getReferenceById(userId));
		order.setCreatedAt(Instant.now());
		LocalDate today = BusinessTime.today();
		order.setOrderNo("%s-%03d".formatted(DateTimeFormatter.BASIC_ISO_DATE.format(today),
				orderNumberRepository.next(today)));
		orderRepository.save(order);
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse update(Long id, UpdateOrderRequest request) {
		Order order = findOpenForUpdate(id);
		if (order.getVersion() != request.version()) {
			throw new ConflictException(ErrorCode.CONFLICT, "This order was changed on another screen. Try again.");
		}
		applyDetails(order, request);
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse addLine(Long id, AddOrderLineRequest request) {
		Order order = findOpenForUpdate(id);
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
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse updateLine(Long id, Long lineId, UpdateOrderLineRequest request) {
		Order order = findOpenForUpdate(id);
		OrderLine line = findNewLine(order, lineId);
		line.setQuantity(request.quantity());
		line.setNote(TextUtil.trimToNull(request.note()));
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse removeLine(Long id, Long lineId) {
		Order order = findOpenForUpdate(id);
		order.getLines().remove(findNewLine(order, lineId));
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse send(Long id, Long userId) {
		Order order = findOpenForUpdate(id);
		List<OrderLine> newLines = order.getLines(LineStatus.NEW);
		if (newLines.isEmpty()) {
			throw new ConflictException(ErrorCode.CONFLICT, "There are no new items to send.");
		}
		// The same time on every line marks them as one kitchen ticket.
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		Map<Long, List<RecipeLine>> recipes = findRecipes(newLines);
		lockIngredients(recipes.values().stream().flatMap(List::stream).map(RecipeLine::getIngredient));

		List<OrderLineIngredient> usages = new ArrayList<>();
		for (OrderLine line : newLines) {
			List<OrderLineIngredient> lineUsages = recipes.getOrDefault(line.getMenuItem().getId(), List.of())
					.stream().map(recipeLine -> newUsage(line, recipeLine)).toList();
			line.setLineCost(lineUsages.stream().map(usage -> usage.getQuantity().multiply(usage.getUnitCost()))
					.reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP));
			line.setStatus(LineStatus.SENT);
			line.setSentAt(now);
			usages.addAll(lineUsages);
		}
		usageRepository.saveAll(usages);
		stockService.sell(order, usages, userRepository.getReferenceById(userId));
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse voidLine(Long id, Long lineId, VoidLineRequest request, AuthUser user) {
		Order order = findOpenForUpdate(id);
		OrderLine line = findLine(order, lineId);
		if (line.getStatus() != LineStatus.SENT) {
			throw new ConflictException(ErrorCode.CONFLICT, "Only items sent to the kitchen can be voided.");
		}
		voidSentLines(order, List.of(line), request.reason().trim(), request.prepared(), user);
		return recalculateAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse updateDeliveryStatus(Long id, DeliveryStatusRequest request) {
		Order order = orderRepository.findByIdForUpdate(id).orElseThrow(this::orderNotFound);
		if (order.getType() != OrderType.DELIVERY) {
			throw new ConflictException(ErrorCode.CONFLICT, "This is not a delivery order.");
		}
		// Customers may pay before or on delivery, so a paid order can still change here.
		if (order.getStatus() != OrderStatus.OPEN && order.getStatus() != OrderStatus.PAID) {
			throw notOpen(order);
		}
		order.setDeliveryStatus(request.status());
		return flushAndRespond(order);
	}

	@Override
	@Transactional
	public OrderResponse cancel(Long id, CancelOrderRequest request, AuthUser user) {
		Order order = findOpenForUpdate(id);
		String reason = request.reason().trim();
		List<OrderLine> sentLines = order.getLines(LineStatus.SENT);
		if (!sentLines.isEmpty()) {
			if (request.prepared() == null) {
				throw new InvalidInputException("prepared", "Select whether the food was already made.");
			}
			voidSentLines(order, sentLines, reason, request.prepared(), user);
		}
		order.setStatus(OrderStatus.CANCELLED);
		order.setCancelReason(reason);
		order.setCancelledBy(userRepository.getReferenceById(user.id()));
		order.setCancelledAt(Instant.now());
		// The total is not recalculated: it stays as the value of the cancelled order.
		return flushAndRespond(order);
	}

	private void voidSentLines(Order order, List<OrderLine> lines, String reason, boolean prepared, AuthUser user) {
		if (user.role() == Role.CASHIER) {
			throw new ApprovalRequiredException(
					"These items were sent to the kitchen. Ask a manager to log in and remove them.");
		}
		User voidedBy = userRepository.getReferenceById(user.id());
		List<OrderLineIngredient> usages = usageRepository.findByLines(lines);
		lockIngredients(usages.stream().map(OrderLineIngredient::getIngredient));
		stockService.reverseSale(order, usages, voidedBy, prepared, reason);
		for (OrderLine line : lines) {
			line.setStatus(LineStatus.VOIDED);
			line.setVoidReason(reason);
			line.setPrepared(prepared);
			line.setVoidedBy(voidedBy);
			line.setVoidedAt(Instant.now());
		}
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
		order.setDeliveryCharge(
				delivery && details.deliveryCharge() != null ? details.deliveryCharge() : BigDecimal.ZERO);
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

	private OrderLineIngredient newUsage(OrderLine line, RecipeLine recipeLine) {
		OrderLineIngredient usage = new OrderLineIngredient();
		usage.setOrderLine(line);
		usage.setIngredient(recipeLine.getIngredient());
		usage.setQuantity(recipeLine.getQuantity().multiply(BigDecimal.valueOf(line.getQuantity())));
		usage.setUnitCost(recipeLine.getIngredient().getAverageCost());
		return usage;
	}

	/** The recipe lines of each menu item. Their ingredients are not loaded yet. */
	private Map<Long, List<RecipeLine>> findRecipes(List<OrderLine> lines) {
		Set<Long> itemIds = lines.stream().map(line -> line.getMenuItem().getId()).collect(Collectors.toSet());
		return recipeLineRepository.findByMenuItems(itemIds).stream()
				.collect(Collectors.groupingBy(line -> line.getMenuItem().getId()));
	}

	/** Must be the first time these ingredients are read, or Hibernate would keep the older values. */
	private void lockIngredients(Stream<Ingredient> ingredients) {
		ingredientRepository.findAllByIdForUpdate(ingredients.map(Ingredient::getId).collect(Collectors.toSet()));
	}

	private List<StockShortageResponse> findShortages(Order order) {
		List<OrderLine> newLines = order.getLines(LineStatus.NEW);
		if (order.getStatus() != OrderStatus.OPEN || newLines.isEmpty()) {
			return List.of();
		}
		Map<Long, List<RecipeLine>> recipes = findRecipes(newLines);
		Map<Long, BigDecimal> needed = new HashMap<>();
		for (OrderLine line : newLines) {
			for (RecipeLine recipeLine : recipes.getOrDefault(line.getMenuItem().getId(), List.of())) {
				needed.merge(recipeLine.getIngredient().getId(),
						recipeLine.getQuantity().multiply(BigDecimal.valueOf(line.getQuantity())), BigDecimal::add);
			}
		}
		return stockService.findShortages(needed);
	}

	private Order findOpenForUpdate(Long id) {
		Order order = orderRepository.findByIdForUpdate(id).orElseThrow(this::orderNotFound);
		if (order.getStatus() != OrderStatus.OPEN) {
			throw notOpen(order);
		}
		return order;
	}

	private OrderLine findNewLine(Order order, Long lineId) {
		OrderLine line = findLine(order, lineId);
		if (line.getStatus() != LineStatus.NEW) {
			throw new ConflictException(ErrorCode.CONFLICT, "This item was already sent to the kitchen.");
		}
		return line;
	}

	private OrderLine findLine(Order order, Long lineId) {
		return order.getLines().stream().filter(line -> lineId.equals(line.getId())).findFirst()
				.orElseThrow(() -> new NotFoundException("This item is no longer in the order."));
	}

	private OrderResponse recalculateAndRespond(Order order) {
		OrderCalculator.recalculate(order);
		return flushAndRespond(order);
	}

	/** Flushing first gives new lines their ID and the order its new version. */
	private OrderResponse flushAndRespond(Order order) {
		orderRepository.flush();
		return orderMapper.toResponse(order, findShortages(order));
	}

	private NotFoundException orderNotFound() {
		return new NotFoundException("Order not found.");
	}

	private ConflictException notOpen(Order order) {
		return new ConflictException(ErrorCode.ORDER_NOT_OPEN,
				"Order " + order.getOrderNo() + " is already " + order.getStatus().name().toLowerCase() + ".");
	}

}
