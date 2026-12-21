package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.StockStatus;
import com.riskhan.yummy_pos._bk.enums.Unit;

public record IngredientResponse(Long id, String name, Unit unit, BigDecimal quantity, BigDecimal reorderLevel,
		StockStatus stockStatus, BigDecimal averageCost, boolean active) {
}
