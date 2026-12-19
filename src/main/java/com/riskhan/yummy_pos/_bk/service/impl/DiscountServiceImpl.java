package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.ApproverRequest;
import com.riskhan.yummy_pos._bk.dto.request.DiscountRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.entity.Approval;
import com.riskhan.yummy_pos._bk.entity.Discount;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.ApprovalType;
import com.riskhan.yummy_pos._bk.enums.DiscountType;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.repository.ApprovalRepository;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.ApprovalService;
import com.riskhan.yummy_pos._bk.service.DiscountService;
import com.riskhan.yummy_pos._bk.service.SettingService;
import com.riskhan.yummy_pos._bk.util.OrderCalculator;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiscountServiceImpl implements DiscountService {

	private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

	private final OrderAccess orderAccess;
	private final ApprovalService approvalService;
	private final ApprovalRepository approvalRepository;
	private final SettingService settingService;

	@Override
	@Transactional
	public OrderResponse set(Long orderId, Long lineId, DiscountRequest request, AuthUser user) {
		Order order = orderAccess.findOpenForUpdate(orderId);
		OrderLine line = lineId == null ? null : findBilledLine(order, lineId);
		checkValue(request, line == null ? order.getSubtotal() : OrderCalculator.gross(line));
		BigDecimal before = OrderCalculator.totalDiscountPercent(order);

		Discount discount = new Discount();
		discount.setType(request.type());
		discount.setValue(request.value());
		discount.setReason(request.reason().trim());
		if (line == null) {
			order.setDiscount(discount);
		}
		else {
			line.setDiscount(discount);
		}
		OrderCalculator.recalculate(order);

		BigDecimal after = OrderCalculator.totalDiscountPercent(order);
		// Lowering a discount that a manager allowed does not need the manager again.
		if (after.compareTo(limit()) > 0 && after.compareTo(before) > 0) {
			requireApproval(order, line, after, user, request.approver());
		}
		return orderAccess.respond(order);
	}

	@Override
	@Transactional
	public OrderResponse remove(Long orderId, Long lineId) {
		Order order = orderAccess.findOpenForUpdate(orderId);
		if (lineId == null) {
			order.setDiscount(null);
		}
		else {
			findBilledLine(order, lineId).setDiscount(null);
		}
		return orderAccess.recalculateAndRespond(order);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void checkBeforePayment(Order order, AuthUser user, ApproverRequest approver) {
		BigDecimal percent = OrderCalculator.totalDiscountPercent(order);
		if (percent.compareTo(limit()) <= 0) {
			return;
		}
		BigDecimal approved = approvalRepository
				.findFirstByOrderIdAndTypeOrderByIdDesc(order.getId(), ApprovalType.DISCOUNT)
				.map(Approval::getApprovedPercent).orElse(BigDecimal.ZERO);
		if (percent.compareTo(approved) > 0) {
			requireApproval(order, null, percent, user, approver);
		}
	}

	private void requireApproval(Order order, OrderLine line, BigDecimal percent, AuthUser user,
			ApproverRequest approver) {
		approvalService.require(ApprovalType.DISCOUNT, order, line, percent, user, approver,
				"The total discount is %s%%. The cashier limit is %s%%.".formatted(plain(percent), plain(limit())));
	}

	private OrderLine findBilledLine(Order order, Long lineId) {
		OrderLine line = orderAccess.findLine(order, lineId);
		if (line.getStatus() == LineStatus.VOIDED) {
			throw new ConflictException(ErrorCode.CONFLICT, "This item was voided.");
		}
		return line;
	}

	private void checkValue(DiscountRequest request, BigDecimal price) {
		if (request.type() == DiscountType.PERCENT && request.value().compareTo(MAX_PERCENT) > 0) {
			throw new InvalidInputException("value", "Use at most 100%.");
		}
		if (request.type() == DiscountType.AMOUNT && request.value().compareTo(price) > 0) {
			throw new InvalidInputException("value", "The discount cannot be more than the price.");
		}
	}

	private BigDecimal limit() {
		return settingService.find().cashierDiscountLimit();
	}

	private String plain(BigDecimal number) {
		return number.stripTrailingZeros().toPlainString();
	}

}
