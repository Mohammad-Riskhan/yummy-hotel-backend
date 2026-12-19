package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PurchaseSummaryResponse(Long id, String supplierName, String invoiceNo, LocalDate purchaseDate,
		BigDecimal totalCost, String createdByName, Instant createdAt) {
}
