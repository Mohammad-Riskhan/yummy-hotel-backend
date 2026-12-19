package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.riskhan.yummy_pos._bk.enums.Unit;

public record PurchaseResponse(Long id, String supplierName, String invoiceNo, LocalDate purchaseDate,
		BigDecimal totalCost, String createdByName, Instant createdAt, List<Line> lines) {

	public record Line(Long ingredientId, String ingredientName, Unit unit, BigDecimal quantity,
			BigDecimal totalCost) {
	}

}
