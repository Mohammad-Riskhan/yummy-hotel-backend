package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.Unit;

public record IngredientResponse(Long id, String name, Unit unit, BigDecimal quantity, BigDecimal reorderLevel,
		BigDecimal averageCost, boolean active) {
}
