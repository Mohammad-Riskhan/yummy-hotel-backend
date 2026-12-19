package com.riskhan.yummy_pos._bk.service.impl;

import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.DATETIME;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.MONEY;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.NUMBER;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.PERCENT;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.PERIOD;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.QUANTITY;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.TEXT;
import static com.riskhan.yummy_pos._bk.enums.ReportColumnType.UNIT_COST;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.response.DashboardResponse;
import com.riskhan.yummy_pos._bk.dto.response.ReportResponse;
import com.riskhan.yummy_pos._bk.enums.ReportColumnType;
import com.riskhan.yummy_pos._bk.enums.ReportName;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.repository.ReportRepository;
import com.riskhan.yummy_pos._bk.repository.ReportRepository.Range;
import com.riskhan.yummy_pos._bk.service.ReportService;
import com.riskhan.yummy_pos._bk.service.SettingService;
import com.riskhan.yummy_pos._bk.util.BusinessTime;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

	private static final int MAX_DAYS = 366;
	/** Every sale writes several movements, so a year of them is too much for one report. */
	private static final int MAX_MOVEMENT_DAYS = 31;
	private static final int TOP_ITEMS = 5;
	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private final ReportRepository reportRepository;
	private final SettingService settingService;

	@Override
	public ReportResponse find(String path, LocalDate from, LocalDate to, boolean byMonth) {
		ReportName name = ReportName.fromPath(path).orElseThrow(() -> new NotFoundException("Report not found."));
		int dayStart = settingService.find().dayStartHour();
		LocalDate today = BusinessTime.businessDate(Instant.now(), dayStart);
		Range range = new Range(from == null ? today : from, to == null ? today : to, dayStart, byMonth);
		if (range.from().isAfter(range.to())) {
			throw new InvalidInputException("to", "The last day must not be before the first day.");
		}
		long days = ChronoUnit.DAYS.between(range.from(), range.to()) + 1;
		if (name == ReportName.STOCK_MOVEMENTS && days > MAX_MOVEMENT_DAYS) {
			throw new InvalidInputException("to", "Choose at most 31 days for stock movements.");
		}
		if (days > MAX_DAYS) {
			throw new InvalidInputException("to", "Choose at most one year.");
		}
		return build(name, range);
	}

	@Override
	public DashboardResponse findToday() {
		int dayStart = settingService.find().dayStartHour();
		LocalDate today = BusinessTime.businessDate(Instant.now(), dayStart);
		Range range = new Range(today, today, dayStart, false);
		Map<String, Object> sales = build(ReportName.SALES, range).totals();
		long orders = number(sales, "orders").longValue();
		BigDecimal billed = number(sales, "netSales").add(number(sales, "refunds"));
		List<DashboardResponse.TopItem> topItems = reportRepository.findItems(range).stream()
				.sorted(Comparator.comparing((Map<String, Object> row) -> number(row, "quantity")).reversed())
				.limit(TOP_ITEMS)
				.map(row -> new DashboardResponse.TopItem((String) row.get("item"), number(row, "quantity"),
						number(row, "sales")))
				.toList();
		return new DashboardResponse(today, orders, number(sales, "netSales"), divide(billed, BigDecimal.valueOf(orders)),
				number(build(ReportName.PROFIT, range).totals(), "grossProfit"), topItems);
	}

	private ReportResponse build(ReportName name, Range range) {
		String period = range.byMonth() ? "Month" : "Day";
		return switch (name) {
			case SALES -> new Builder(reportRepository.findSales(range))
					.column("period", period, PERIOD).total("orders", "Orders", NUMBER)
					.total("grossSales", "Gross sales", MONEY).total("discounts", "Discounts", MONEY)
					.total("deliveryCharges", "Delivery charges", MONEY).total("refunds", "Refunds", MONEY)
					.total("netSales", "Net sales", MONEY).build(name, range);
			case PROFIT -> new Builder(reportRepository.findProfit(range))
					.column("period", period, PERIOD).total("netSales", "Net sales", MONEY)
					.total("ingredientCost", "Ingredient cost", MONEY).total("wastage", "Wastage", MONEY)
					.calculated("grossProfit", "Gross profit", MONEY, row -> number(row, "netSales")
							.subtract(number(row, "ingredientCost")).subtract(number(row, "wastage")))
					.calculated("margin", "Margin", PERCENT,
							row -> percent(number(row, "grossProfit"), number(row, "netSales")))
					.build(name, range);
			case ITEMS -> withProfit(new Builder(reportRepository.findItems(range)).column("item", "Item", TEXT)
					.column("category", "Category", TEXT)).build(name, range);
			case CATEGORIES -> withProfit(new Builder(reportRepository.findCategories(range))
					.column("category", "Category", TEXT)).build(name, range);
			case ORDER_TYPES -> new Builder(reportRepository.findOrderTypes(range))
					.column("type", "Order type", TEXT).total("orders", "Orders", NUMBER)
					.total("sales", "Sales", MONEY)
					.calculated("averageBill", "Average bill", MONEY,
							row -> divide(number(row, "sales"), number(row, "orders")))
					.total("refunds", "Refunds", MONEY).total("netSales", "Net sales", MONEY).build(name, range);
			case PAYMENTS -> new Builder(reportRepository.findPayments(range))
					.column("method", "Method", TEXT).total("payments", "Payments", NUMBER)
					.total("received", "Received", MONEY).total("refunded", "Refunded", MONEY)
					.total("remaining", "Remaining", MONEY).build(name, range);
			case DISCOUNTS -> new Builder(reportRepository.findDiscounts(range))
					.column("time", "Paid", DATETIME).column("orderNo", "Order", TEXT)
					.column("discountOn", "Discount on", TEXT).total("amount", "Amount", MONEY)
					.column("percent", "Discount", PERCENT).column("reason", "Reason", TEXT)
					.column("cashier", "Cashier", TEXT).column("approver", "Approved by", TEXT).build(name, range);
			case REMOVALS -> new Builder(reportRepository.findRemovals(range))
					.column("time", "Time", DATETIME).column("action", "Action", TEXT).column("orderNo", "Order", TEXT)
					.column("item", "Item", TEXT).column("value", "Value", MONEY).column("reason", "Reason", TEXT)
					.column("user", "By", TEXT).column("approver", "Approved by", TEXT).build(name, range);
			case STOCK -> new Builder(reportRepository.findStock(range))
					.column("ingredient", "Ingredient", TEXT).column("quantity", "In stock", QUANTITY)
					.column("reorderLevel", "Reorder level", QUANTITY).column("averageCost", "Average cost", UNIT_COST)
					.total("value", "Stock value", MONEY).column("status", "Status", TEXT).build(name, range);
			case STOCK_MOVEMENTS -> new Builder(reportRepository.findStockMovements(range))
					.column("time", "Time", DATETIME).column("ingredient", "Ingredient", TEXT)
					.column("type", "Type", TEXT).column("quantityChange", "Change", QUANTITY)
					.column("quantityAfter", "Stock after", QUANTITY).column("reason", "Reason", TEXT)
					.column("user", "By", TEXT).build(name, range);
			case PURCHASES -> new Builder(reportRepository.findPurchases(range))
					.column("supplier", "Supplier", TEXT).column("ingredient", "Ingredient", TEXT)
					.column("quantity", "Quantity", QUANTITY).total("cost", "Cost", MONEY)
					.column("averageCost", "Average cost", UNIT_COST).build(name, range);
		};
	}

	private Builder withProfit(Builder builder) {
		return builder.total("quantity", "Sold", NUMBER).total("sales", "Sales", MONEY).total("cost", "Cost", MONEY)
				.calculated("profit", "Profit", MONEY, row -> number(row, "sales").subtract(number(row, "cost")))
				.calculated("margin", "Margin", PERCENT, row -> percent(number(row, "profit"), number(row, "sales")));
	}

	private static BigDecimal number(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
	}

	private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
		return divide(part.multiply(HUNDRED), whole);
	}

	/** Null when there is nothing to divide by. The screen shows a dash. */
	private static BigDecimal divide(BigDecimal amount, BigDecimal by) {
		return by.signum() == 0 ? null : amount.divide(by, 2, RoundingMode.HALF_UP);
	}

	/** Collects the columns, and works out calculated values and totals in the same way for every report. */
	private static final class Builder {

		private final List<Map<String, Object>> rows;
		private final List<ReportResponse.Column> columns = new ArrayList<>();
		private final Map<String, Object> totals = new LinkedHashMap<>();

		Builder(List<Map<String, Object>> rows) {
			this.rows = rows;
		}

		Builder column(String key, String label, ReportColumnType type) {
			columns.add(new ReportResponse.Column(key, label, type));
			return this;
		}

		/** A column with its sum at the bottom. */
		Builder total(String key, String label, ReportColumnType type) {
			totals.put(key, rows.stream().map(row -> number(row, key)).reduce(BigDecimal.ZERO, BigDecimal::add));
			return column(key, label, type);
		}

		/** Worked out from earlier columns. The total uses the totals of those columns. */
		Builder calculated(String key, String label, ReportColumnType type,
				Function<Map<String, Object>, BigDecimal> formula) {
			rows.forEach(row -> row.put(key, formula.apply(row)));
			totals.put(key, formula.apply(totals));
			return column(key, label, type);
		}

		ReportResponse build(ReportName name, Range range) {
			for (ReportResponse.Column column : columns) {
				for (Map<String, Object> row : rows) {
					if (column.type() == DATETIME) {
						row.put(column.key(), ((LocalDateTime) row.get(column.key())).toInstant(ZoneOffset.UTC));
					}
					if (column.type() == PERCENT && row.get(column.key()) != null) {
						row.put(column.key(), number(row, column.key()).setScale(2, RoundingMode.HALF_UP));
					}
				}
			}
			return new ReportResponse(name.getTitle(), range.from(), range.to(), columns, rows, totals);
		}

	}

}
