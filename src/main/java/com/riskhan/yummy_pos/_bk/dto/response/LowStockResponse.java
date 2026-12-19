package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.StockStatus;
import com.riskhan.yummy_pos._bk.enums.Unit;

/** Cashiers can see this, so it has no cost. */
public record LowStockResponse(Long id, String name, Unit unit, BigDecimal quantity, BigDecimal reorderLevel,
		StockStatus stockStatus) {
}
