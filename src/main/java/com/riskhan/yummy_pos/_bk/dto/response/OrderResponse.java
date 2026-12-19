package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;
import com.riskhan.yummy_pos._bk.enums.DiscountType;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;
import com.riskhan.yummy_pos._bk.enums.PaymentMethod;

/** Cashiers can see this, so it has no ingredient cost. */
public record OrderResponse(Long id, String orderNo, OrderType type, OrderStatus status, Long tableId,
		String tableName, String customerName, String customerPhone, String customerAddress,
		DeliveryStatus deliveryStatus, BigDecimal subtotal, DiscountInfo discount, BigDecimal totalDiscountPercent,
		BigDecimal deliveryCharge, BigDecimal total, String createdByName, Instant createdAt,
		List<PaymentInfo> payments, String paidByName, Instant paidAt, String cancelReason, String cancelledByName,
		Instant cancelledAt, String refundReason, PaymentMethod refundMethod, String refundedByName,
		Instant refundedAt, long version, List<Line> lines, List<StockShortageResponse> shortages) {

	public record Line(Long id, Long menuItemId, String itemName, BigDecimal unitPrice, int quantity,
			DiscountInfo discount, BigDecimal lineNet, String note, LineStatus status, Instant sentAt,
			String voidReason, Boolean prepared, String voidedByName) {
	}

	public record DiscountInfo(DiscountType type, BigDecimal value, BigDecimal amount, String reason) {
	}

	public record PaymentInfo(PaymentMethod method, BigDecimal amount, BigDecimal cashReceived,
			BigDecimal changeGiven, String referenceNo) {
	}

}
