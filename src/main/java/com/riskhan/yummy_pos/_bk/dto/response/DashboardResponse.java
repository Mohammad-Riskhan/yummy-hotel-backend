package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Figures of the current business day.
 *
 * @param netSales after refunds made today
 * @param averageBill null when there are no orders
 */
public record DashboardResponse(LocalDate date, long orders, BigDecimal netSales, BigDecimal averageBill,
		BigDecimal grossProfit, List<TopItem> topItems) {

	public record TopItem(String name, BigDecimal quantity, BigDecimal sales) {
	}

}
