package com.riskhan.yummy_pos._bk.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.riskhan.yummy_pos._bk.util.BusinessTime;

import lombok.RequiredArgsConstructor;

/**
 * Read-only figures for reports. Sales count on the day the order was paid, refunds on the day of the
 * refund, so reports of past days do not change.
 */
@Repository
@RequiredArgsConstructor
public class ReportRepository {

	private static final String DAY = "%Y-%m-%d";
	private static final String MONTH = "%Y-%m";

	private static final String PAID = "o.paid_at >= :from and o.paid_at < :until";
	private static final String REFUNDED = "o.refunded_at >= :from and o.refunded_at < :until";

	/** Sold lines with their part of the bill discount. A rounding difference goes to the largest line. */
	private static final String SOLD_LINES = """
			with sold as (
				select l.order_id, l.menu_item_id, l.item_name, l.quantity, l.line_net, l.line_cost,
					coalesce(o.discount_amount, 0) bill_discount,
					coalesce(round(o.discount_amount * l.line_net / nullif(o.subtotal, 0), 2), 0) share,
					row_number() over (partition by l.order_id order by l.line_net desc, l.id) position
				from orders o join order_line l on l.order_id = o.id and l.status = 'SENT'
				where o.paid_at >= :from and o.paid_at < :until
			), shared as (
				select sold.*, line_net - share
					- if(position = 1, bill_discount - sum(share) over (partition by order_id), 0) sales
				from sold
			)
			""";

	private final NamedParameterJdbcTemplate jdbc;

	/**
	 * @param dayStartHour the hour when a business day starts
	 */
	public record Range(LocalDate from, LocalDate to, int dayStartHour, boolean byMonth) {
	}

	public List<Map<String, Object>> findSales(Range range) {
		return query("""
				select period, sum(orders) orders, sum(gross) grossSales, sum(discounts) discounts,
					sum(delivery) deliveryCharges, sum(refunds) refunds,
					sum(gross) - sum(discounts) + sum(delivery) - sum(refunds) netSales
				from (
					select period, 1 orders, gross, gross + delivery - total discounts, delivery, 0 refunds
					from (
						select %s period, o.total, o.delivery_charge delivery,
							(select coalesce(sum(l.unit_price * l.quantity), 0) from order_line l
								where l.order_id = o.id and l.status = 'SENT') gross
						from orders o where %s
					) paid
					union all
					select %s, 0, 0, 0, 0, o.total from orders o where %s
				) entries
				group by period order by period
				""".formatted(period("o.paid_at"), PAID, period("o.refunded_at"), REFUNDED), range);
	}

	public List<Map<String, Object>> findProfit(Range range) {
		return query("""
				select period, sum(net) netSales, sum(cost) ingredientCost, round(sum(waste), 2) wastage
				from (
					select %s period, o.total net,
						(select coalesce(sum(l.line_cost), 0) from order_line l
							where l.order_id = o.id and l.status = 'SENT') cost, 0 waste
					from orders o where %s
					union all
					select %s, -o.total, 0, 0 from orders o where %s
					union all
					select %s, 0, 0, -m.quantity_change * m.unit_cost from stock_movement m
					where m.type = 'WASTAGE' and m.created_at >= :from and m.created_at < :until
				) entries
				group by period order by period
				""".formatted(period("o.paid_at"), PAID, period("o.refunded_at"), REFUNDED, period("m.created_at")),
				range);
	}

	public List<Map<String, Object>> findItems(Range range) {
		return query(SOLD_LINES + """
				select s.item_name item, c.name category, sum(s.quantity) quantity, sum(s.sales) sales,
					coalesce(sum(s.line_cost), 0) cost
				from shared s join menu_item i on i.id = s.menu_item_id join category c on c.id = i.category_id
				group by s.menu_item_id, s.item_name, c.name
				order by sales desc, item
				""", range);
	}

	public List<Map<String, Object>> findCategories(Range range) {
		return query(SOLD_LINES + """
				select c.name category, sum(s.quantity) quantity, sum(s.sales) sales,
					coalesce(sum(s.line_cost), 0) cost
				from shared s join menu_item i on i.id = s.menu_item_id join category c on c.id = i.category_id
				group by c.id, c.name
				order by sales desc, category
				""", range);
	}

	public List<Map<String, Object>> findOrderTypes(Range range) {
		return query("""
				select case type when 'DINE_IN' then 'Dine-in' when 'TAKEAWAY' then 'Takeaway' else 'Delivery' end type,
					sum(orders) orders, sum(sales) sales, sum(refunds) refunds, sum(sales) - sum(refunds) netSales
				from (
					select o.type, 1 orders, o.total sales, 0 refunds from orders o where %s
					union all
					select o.type, 0, 0, o.total from orders o where %s
				) entries
				group by entries.type order by netSales desc
				""".formatted(PAID, REFUNDED), range);
	}

	public List<Map<String, Object>> findPayments(Range range) {
		return query("""
				select case method when 'CASH' then 'Cash' when 'CARD' then 'Card' else 'QR / transfer' end method,
					sum(payments) payments, sum(received) received, sum(refunded) refunded,
					sum(received) - sum(refunded) remaining
				from (
					select p.method, 1 payments, p.amount received, 0 refunded
					from orders o join payment p on p.order_id = o.id where %s
					union all
					select o.refund_method, 0, 0, o.total from orders o where %s
				) entries
				group by entries.method order by received desc
				""".formatted(PAID, REFUNDED), range);
	}

	public List<Map<String, Object>> findDiscounts(Range range) {
		String approver = """
				(select u.full_name from approval a join users u on u.id = a.approved_by
					where a.order_id = o.id and a.type = 'DISCOUNT' and a.order_line_id %s
					order by a.id desc limit 1)""";
		return query("""
				select o.paid_at time, o.order_no orderNo, l.item_name discountOn, l.discount_amount amount,
					l.discount_amount * 100 / (l.unit_price * l.quantity) percent, l.discount_reason reason,
					u.full_name cashier, coalesce(%s, %s) approver
				from orders o join order_line l on l.order_id = o.id and l.status = 'SENT'
					join users u on u.id = o.paid_by
				where %s and l.discount_amount > 0
				union all
				select o.paid_at, o.order_no, 'Whole bill', o.discount_amount,
					o.discount_amount * 100 / o.subtotal, o.discount_reason, u.full_name, %s
				from orders o join users u on u.id = o.paid_by
				where %s and o.discount_amount > 0
				order by time, orderNo
				""".formatted(approver.formatted("= l.id"), approver.formatted("is null"), PAID,
				approver.formatted("is null"), PAID), range);
	}

	public List<Map<String, Object>> findRemovals(Range range) {
		// Cancelling an order also voids its lines. Those lines have no approval of their own.
		return query("""
				select o.cancelled_at time, 'Cancelled order' action, o.order_no orderNo, null item, o.total value,
					o.cancel_reason reason, u.full_name user,
					(select au.full_name from approval a join users au on au.id = a.approved_by
						where a.order_id = o.id and a.type = 'VOID_LINE' and a.order_line_id is null
						order by a.id desc limit 1) approver
				from orders o join users u on u.id = o.cancelled_by
				where o.cancelled_at >= :from and o.cancelled_at < :until
				union all
				select l.voided_at, 'Voided item', o.order_no, concat(l.quantity, ' × ', l.item_name), l.line_net,
					l.void_reason, u.full_name, au.full_name
				from order_line l join orders o on o.id = l.order_id join users u on u.id = l.voided_by
					left join approval a on a.order_line_id = l.id and a.type = 'VOID_LINE'
					left join users au on au.id = a.approved_by
				where l.voided_at >= :from and l.voided_at < :until and (a.id is not null or o.status <> 'CANCELLED')
				union all
				select o.refunded_at, 'Refund', o.order_no, null, o.total, o.refund_reason, u.full_name, null
				from orders o join users u on u.id = o.refunded_by
				where o.refunded_at >= :from and o.refunded_at < :until
				order by time, orderNo
				""", range);
	}

	/** Inactive ingredients are listed only while some stock is left. */
	public List<Map<String, Object>> findStock(Range range) {
		return query("""
				select name ingredient, unit, quantity, reorder_level reorderLevel, average_cost averageCost,
					round(quantity * average_cost, 2) value,
					case when quantity <= 0 then 'Out' when quantity <= reorder_level then 'Low' else 'In stock' end status
				from ingredient where active or quantity <> 0
				order by name
				""", range);
	}

	public List<Map<String, Object>> findStockMovements(Range range) {
		return query("""
				select m.created_at time, i.name ingredient, i.unit,
					case m.type when 'PURCHASE' then 'Purchase' when 'SALE' then 'Sale' when 'WASTAGE' then 'Wastage'
						when 'VOID_RETURN' then 'Returned from void' else 'Stock count' end type,
					m.quantity_change quantityChange, m.quantity_after quantityAfter, m.reason, u.full_name user
				from stock_movement m join ingredient i on i.id = m.ingredient_id join users u on u.id = m.user_id
				where m.created_at >= :from and m.created_at < :until
				order by m.id
				""", range);
	}

	public List<Map<String, Object>> findPurchases(Range range) {
		return query("""
				select s.name supplier, i.name ingredient, i.unit, sum(l.quantity) quantity, sum(l.total_cost) cost,
					sum(l.total_cost) / sum(l.quantity) averageCost
				from purchase p join supplier s on s.id = p.supplier_id join purchase_line l on l.purchase_id = p.id
					join ingredient i on i.id = l.ingredient_id
				where p.purchase_date between :fromDate and :toDate
				group by s.id, s.name, i.id, i.name, i.unit
				order by supplier, ingredient
				""", range);
	}

	/** The business day or month of a UTC time, as text. */
	private String period(String column) {
		return "date_format(date_add(" + column + ", interval :shift minute), :period)";
	}

	private List<Map<String, Object>> query(String sql, Range range) {
		Instant from = BusinessTime.startOf(range.from(), range.dayStartHour());
		Instant until = BusinessTime.startOf(range.to().plusDays(1), range.dayStartHour());
		int zoneMinutes = BusinessTime.ZONE.getRules().getOffset(from).getTotalSeconds() / 60;
		Map<String, Object> values = Map.of("from", LocalDateTime.ofInstant(from, ZoneOffset.UTC), "until",
				LocalDateTime.ofInstant(until, ZoneOffset.UTC), "fromDate", range.from(), "toDate", range.to(),
				"shift", zoneMinutes - range.dayStartHour() * 60, "period", range.byMonth() ? MONTH : DAY);
		return jdbc.queryForList(sql, values);
	}

}
