package com.riskhan.yummy_pos._bk.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.dto.response.OrderSummaryResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.Discount;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.Payment;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.util.OrderCalculator;

@Component
public class OrderMapper {

	public OrderSummaryResponse toSummary(Order order) {
		return new OrderSummaryResponse(order.getId(), order.getOrderNo(), order.getType(), order.getStatus(),
				tableName(order), order.getCustomerName(), order.getDeliveryStatus(), order.getTotal(),
				order.getCreatedBy().getFullName(), order.getCreatedAt());
	}

	public OrderResponse toResponse(Order order, List<StockShortageResponse> shortages) {
		return new OrderResponse(order.getId(), order.getOrderNo(), order.getType(), order.getStatus(),
				order.getTable() == null ? null : order.getTable().getId(), tableName(order),
				order.getCustomerName(), order.getCustomerPhone(), order.getCustomerAddress(),
				order.getDeliveryStatus(), order.getSubtotal(), toResponse(order.getDiscount()),
				OrderCalculator.totalDiscountPercent(order), order.getDeliveryCharge(), order.getTotal(),
				order.getCreatedBy().getFullName(), order.getCreatedAt(),
				order.getPayments().stream().map(this::toResponse).toList(), fullName(order.getPaidBy()),
				order.getPaidAt(), order.getCancelReason(), fullName(order.getCancelledBy()), order.getCancelledAt(),
				order.getRefundReason(), order.getRefundMethod(), fullName(order.getRefundedBy()),
				order.getRefundedAt(), order.getVersion(),
				order.getLines().stream().map(this::toResponse).toList(), shortages);
	}

	private OrderResponse.Line toResponse(OrderLine line) {
		return new OrderResponse.Line(line.getId(), line.getMenuItem().getId(), line.getItemName(),
				line.getUnitPrice(), line.getQuantity(), toResponse(line.getDiscount()), line.getLineNet(),
				line.getNote(), line.getStatus(), line.getSentAt(), line.getVoidReason(), line.getPrepared(), fullName(line.getVoidedBy()));
	}

	private OrderResponse.DiscountInfo toResponse(Discount discount) {
		return discount == null ? null : new OrderResponse.DiscountInfo(discount.getType(), discount.getValue(),
				discount.getAmount(), discount.getReason());
	}

	private OrderResponse.PaymentInfo toResponse(Payment payment) {
		return new OrderResponse.PaymentInfo(payment.getMethod(), payment.getAmount(), payment.getCashReceived(),
				payment.getChangeGiven(), payment.getReferenceNo());
	}

	private String tableName(Order order) {
		return order.getTable() == null ? null : order.getTable().getName();
	}

	private String fullName(User user) {
		return user == null ? null : user.getFullName();
	}

}
