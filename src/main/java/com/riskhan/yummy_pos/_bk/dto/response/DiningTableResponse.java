package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

/** The order fields are null while the table is free. */
public record DiningTableResponse(Long id, String name, int seats, boolean active, Long openOrderId,
		String openOrderNo, BigDecimal openOrderTotal, Instant openedAt) {
}
