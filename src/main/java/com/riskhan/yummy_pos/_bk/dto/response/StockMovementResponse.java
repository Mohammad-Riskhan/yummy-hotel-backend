package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

import com.riskhan.yummy_pos._bk.enums.StockMovementType;
import com.riskhan.yummy_pos._bk.enums.StockReferenceType;
import com.riskhan.yummy_pos._bk.enums.Unit;

public record StockMovementResponse(Long id, Long ingredientId, String ingredientName, Unit unit,
		StockMovementType type, BigDecimal quantityChange, BigDecimal quantityAfter, BigDecimal unitCost,
		StockReferenceType referenceType, Long referenceId, String reason, String userName, Instant createdAt) {
}
