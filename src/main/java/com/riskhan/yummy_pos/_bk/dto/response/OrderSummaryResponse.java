package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;

public record OrderSummaryResponse(Long id, String orderNo, OrderType type, OrderStatus status, String tableName,
		String customerName, DeliveryStatus deliveryStatus, BigDecimal total, String createdByName,
		Instant createdAt) {
}
