package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.Unit;

public record RecipeLineResponse(Long ingredientId, String ingredientName, Unit unit, BigDecimal quantity,
		BigDecimal averageCost) {
}
