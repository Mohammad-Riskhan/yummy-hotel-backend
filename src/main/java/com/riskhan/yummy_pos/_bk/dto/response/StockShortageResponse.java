package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.Unit;

/** A warning only: the sale is still allowed. */
public record StockShortageResponse(String ingredientName, Unit unit, BigDecimal needed, BigDecimal inStock) {
}
