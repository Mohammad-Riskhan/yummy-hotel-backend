package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;

/** Cashiers can see this, so it has no ingredient cost. */
public record OrderResponse(Long id, String orderNo, OrderType type, OrderStatus status, Long tableId,
		String tableName, String customerName, String customerPhone, String customerAddress,
		DeliveryStatus deliveryStatus, BigDecimal subtotal, BigDecimal deliveryCharge, BigDecimal total,
		String createdByName, Instant createdAt, String cancelReason, String cancelledByName, Instant cancelledAt,
		long version, List<Line> lines, List<StockShortageResponse> shortages) {

	public record Line(Long id, Long menuItemId, String itemName, BigDecimal unitPrice, int quantity,
			BigDecimal lineNet, String note, LineStatus status, Instant sentAt, String voidReason,
			Boolean prepared, String voidedByName) {
	}

}
