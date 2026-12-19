package com.riskhan.yummy_pos._bk.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.ReportName;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.util.BusinessTime;

class ReportApiTests extends ApiTestSupport {

	@Autowired
	private JdbcTemplate jdbc;

	private User manager;
	private User cashier;
	private long rice;
	private long juice;
	private LocalDate today;

	@BeforeEach
	void setUp() {
		clearDatabase();
		manager = saveUser("manager", Role.MANAGER);
		cashier = saveUser("cash", Role.CASHIER);
		today = BusinessTime.businessDate(Instant.now(), 4);
		// Two portions of rice and one juice cost Rs. 990, as in spec section 4.2.
		rice = saveItem("Food", "Chicken Fried Rice", 1200, 450);
		juice = saveItem("Drinks", "Lime Juice", 300, 90);
	}

	@Test
	void profitMatchesTheSpecExample() throws Exception {
		paySpecOrder();
		report("profit", today, today).andExpect(status().isOk())
				.andExpect(jsonPath("$.rows.length()").value(1))
				.andExpect(jsonPath("$.rows[0].period").value(today.toString()))
				.andExpect(jsonPath("$.rows[0].netSales").value(2337.00))
				.andExpect(jsonPath("$.rows[0].ingredientCost").value(990.00))
				.andExpect(jsonPath("$.rows[0].grossProfit").value(1347.00))
				.andExpect(jsonPath("$.totals.margin").value(57.64));
		report("sales", today, today).andExpect(jsonPath("$.totals.orders").value(1))
				.andExpect(jsonPath("$.totals.grossSales").value(2700.00))
				.andExpect(jsonPath("$.totals.discounts").value(363.00))
				.andExpect(jsonPath("$.totals.netSales").value(2337.00));
	}

	@Test
	void billDiscountIsSharedBetweenItems() throws Exception {
		paySpecOrder();
		// 5% of 2,160 is 108 and 5% of 300 is 15.
		report("items", today, today).andExpect(jsonPath("$.rows[0].item").value("Chicken Fried Rice"))
				.andExpect(jsonPath("$.rows[0].quantity").value(2))
				.andExpect(jsonPath("$.rows[0].sales").value(2052.00))
				.andExpect(jsonPath("$.rows[0].profit").value(1152.00))
				.andExpect(jsonPath("$.rows[1].sales").value(285.00))
				.andExpect(jsonPath("$.totals.sales").value(2337.00));
		report("categories", today, today).andExpect(jsonPath("$.rows[0].category").value("Food"))
				.andExpect(jsonPath("$.rows[1].category").value("Drinks"));
	}

	@Test
	void roundingDifferenceGoesToTheLargestLine() throws Exception {
		long first = saveItem("A", "Tea", 100, 0);
		long second = saveItem("B", "Coffee", 100, 0);
		long third = saveItem("C", "Milk", 101, 0);
		long id = open();
		for (long item : List.of(first, second, third)) {
			add(id, item, 1);
		}
		discount(id, null, "AMOUNT", "0.10");
		pay(id, "300.90");
		// Shares of 0.03 each leave 0.01, which goes to the milk.
		report("items", today, today).andExpect(jsonPath("$.totals.sales").value(300.90))
				.andExpect(jsonPath("$.rows[0].item").value("Milk"))
				.andExpect(jsonPath("$.rows[0].sales").value(100.96))
				.andExpect(jsonPath("$.rows[1].sales").value(99.97));
	}

	@Test
	void refundTodayDoesNotChangeYesterday() throws Exception {
		long id = paySpecOrder();
		moveBackOneDay(id);
		mvc.perform(json(as(manager, post("/api/orders/" + id + "/refund")),
				"{\"reason\":\"Cold food\",\"method\":\"CASH\"}")).andExpect(status().isOk());
		LocalDate yesterday = today.minusDays(1);

		// Acceptance test 12
		report("sales", yesterday, yesterday).andExpect(jsonPath("$.totals.netSales").value(2337.00))
				.andExpect(jsonPath("$.totals.refunds").value(0));
		report("sales", today, today).andExpect(jsonPath("$.totals.orders").value(0))
				.andExpect(jsonPath("$.totals.netSales").value(-2337.00));
		report("sales", yesterday, today).andExpect(jsonPath("$.rows.length()").value(2))
				.andExpect(jsonPath("$.totals.netSales").value(0.0));
		report("payments", yesterday, today).andExpect(jsonPath("$.rows[0].method").value("Card"))
				.andExpect(jsonPath("$.totals.remaining").value(0.0));
		report("removals", today, today).andExpect(jsonPath("$.rows.length()").value(1))
				.andExpect(jsonPath("$.rows[0].action").value("Refund"));
	}

	@Test
	void salesAfterMidnightBelongToTheDayBefore() throws Exception {
		long id = open();
		add(id, juice, 1);
		pay(id, "300");
		// 03:59 and then 04:00 on 2 March in Colombo
		setPaidAt(id, "2026-03-01 22:29:59");
		report("sales", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2))
				.andExpect(jsonPath("$.rows[0].period").value("2026-03-01"));
		report("sales", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 2)).andExpect(jsonPath("$.rows").isEmpty());
		setPaidAt(id, "2026-03-01 22:30:00");
		report("sales", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2))
				.andExpect(jsonPath("$.rows[0].period").value("2026-03-02"));
		mvc.perform(as(manager, get("/api/reports/sales?from=2026-01-01&to=2026-12-31&byMonth=true")))
				.andExpect(jsonPath("$.rows[0].period").value("2026-03"));
	}

	@Test
	void preparedVoidIsWastageAndListedOnce() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		add(id, juice, 1);
		mvc.perform(as(cashier, post("/api/orders/" + id + "/send")));
		mvc.perform(json(as(manager, post("/api/orders/" + id + "/lines/" + line + "/void")),
				"{\"reason\":\"Dropped\",\"prepared\":true}")).andExpect(status().isOk());
		// Acceptance test 11
		report("profit", today, today).andExpect(jsonPath("$.rows[0].wastage").value(450.00))
				.andExpect(jsonPath("$.rows[0].grossProfit").value(-450.00))
				.andExpect(jsonPath("$.rows[0].margin").doesNotExist());
		mvc.perform(json(as(cashier, post("/api/orders/" + id + "/cancel")), """
				{"reason":"Left","prepared":false,"approver":{"username":"manager","password":"%s"}}"""
				.formatted(PASSWORD))).andExpect(status().isOk());
		report("removals", today, today).andExpect(jsonPath("$.rows.length()").value(2))
				.andExpect(jsonPath("$.rows[0].action").value("Voided item"))
				.andExpect(jsonPath("$.rows[0].item").value("1 × Chicken Fried Rice"))
				.andExpect(jsonPath("$.rows[1].action").value("Cancelled order"))
				.andExpect(jsonPath("$.rows[1].value").value(300.00))
				.andExpect(jsonPath("$.rows[1].user").value("cash"))
				.andExpect(jsonPath("$.rows[1].approver").value("manager"));
	}

	@Test
	void discountsShowReasonAndApprover() throws Exception {
		paySpecOrder();
		report("discounts", today, today).andExpect(jsonPath("$.rows.length()").value(2))
				.andExpect(jsonPath("$.rows[0].percent").value(10.00))
				.andExpect(jsonPath("$.rows[0].approver").value("manager"))
				.andExpect(jsonPath("$.rows[1].discountOn").value("Whole bill"))
				.andExpect(jsonPath("$.rows[1].cashier").value("cash"))
				.andExpect(jsonPath("$.totals.amount").value(363.00));
	}

	@Test
	void dashboardShowsToday() throws Exception {
		mvc.perform(as(manager, get("/api/reports/dashboard"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.orders").value(0)).andExpect(jsonPath("$.averageBill").doesNotExist());
		paySpecOrder();
		long id = open();
		add(id, juice, 1);
		pay(id, "300");
		mvc.perform(as(manager, get("/api/reports/dashboard")))
				.andExpect(jsonPath("$.date").value(today.toString())).andExpect(jsonPath("$.orders").value(2))
				.andExpect(jsonPath("$.netSales").value(2637.00))
				.andExpect(jsonPath("$.averageBill").value(1318.50))
				.andExpect(jsonPath("$.grossProfit").value(1557.00))
				.andExpect(jsonPath("$.topItems.length()").value(2))
				.andExpect(jsonPath("$.topItems[0].sales").value(2052.00));
	}

	@Test
	void everyReportWorksWithAndWithoutData() throws Exception {
		for (boolean data : new boolean[] { false, true }) {
			if (data) {
				paySpecOrder();
				jdbc.update("insert into supplier (name) values ('Market')");
				jdbc.update("""
						insert into purchase (supplier_id, purchase_date, total_cost, created_by, created_at)
						select s.id, ?, 1300, u.id, now() from supplier s, users u where u.username = 'manager'""", today);
				jdbc.update("""
						insert into purchase_line (purchase_id, ingredient_id, quantity, total_cost)
						select p.id, i.id, 5000, 1300 from purchase p, ingredient i where i.name = 'For Lime Juice'""");
			}
			for (ReportName name : ReportName.values()) {
				report(name.getPath(), today, today).andExpect(status().isOk());
				csv(name.getPath());
			}
		}
		report("purchases", today, today).andExpect(jsonPath("$.rows[0].averageCost").value(0.26));
		report("stock", today, today).andExpect(jsonPath("$.rows.length()").value(2));
		report("order-types", today, today).andExpect(jsonPath("$.rows[0].type").value("Takeaway"))
				.andExpect(jsonPath("$.rows[0].averageBill").value(2337.00));
	}

	@Test
	void csvIsSafeForExcel() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		mvc.perform(json(as(manager, put("/api/orders/" + id + "/lines/" + line + "/discount")),
				"{\"type\":\"PERCENT\",\"value\":10,\"reason\":\"=1+1, \\\"hi\\\"\"}")).andExpect(status().isOk());
		pay(id, "1080");
		String csv = csv("discounts");
		assertThat(csv).startsWith("\uFEFF\"Paid\",\"Order\"").contains("\"'=1+1, \"\"hi\"\"\"").contains(",120.00,10.00,")
				.contains("Total,");
		assertThat(csv("stock")).contains("\"Unit\"").contains("\"G\"");
	}

	@Test
	void onlyManagersSeeReports() throws Exception {
		// Acceptance test 4
		mvc.perform(as(cashier, get("/api/reports/profit"))).andExpect(status().isForbidden());
		mvc.perform(as(cashier, get("/api/reports/profit?format=csv"))).andExpect(status().isForbidden());
		mvc.perform(as(cashier, get("/api/reports/dashboard"))).andExpect(status().isForbidden());
		mvc.perform(as(manager, get("/api/reports/wrong"))).andExpect(status().isNotFound());
		report("sales", today, today.minusDays(1)).andExpect(status().isBadRequest());
		report("sales", today.minusYears(2), today).andExpect(status().isBadRequest());
		report("stock-movements", today.minusDays(30), today).andExpect(status().isOk());
		report("stock-movements", today.minusDays(31), today).andExpect(status().isBadRequest());
	}

	/** The example of spec section 4.1, paid by card: Rs. 2,337.00. */
	private long paySpecOrder() throws Exception {
		long id = open();
		long line = add(id, rice, 2);
		add(id, juice, 1);
		discount(id, line, "PERCENT", "10");
		discount(id, null, "PERCENT", "5");
		pay(id, "2337");
		return id;
	}

	private void moveBackOneDay(long id) {
		jdbc.update("update orders set paid_at = date_sub(paid_at, interval 1 day) where id = ?", id);
	}

	private void setPaidAt(long id, String utc) {
		jdbc.update("update orders set paid_at = ? where id = ?", utc, id);
	}

	private ResultActions report(String name, LocalDate from, LocalDate to) throws Exception {
		return mvc.perform(as(manager, get("/api/reports/" + name + "?from=" + from + "&to=" + to)));
	}

	private String csv(String name) throws Exception {
		return mvc.perform(as(manager, get("/api/reports/" + name + "?format=csv"))).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private void discount(long id, Long lineId, String type, String value) throws Exception {
		String path = "/api/orders/" + id + (lineId == null ? "" : "/lines/" + lineId) + "/discount";
		mvc.perform(json(as(manager, put(path)),
				"{\"type\":\"" + type + "\",\"value\":" + value + ",\"reason\":\"Regular customer\"}"))
				.andExpect(status().isOk());
	}

	private void pay(long id, String amount) throws Exception {
		mvc.perform(json(as(cashier, post("/api/orders/" + id + "/pay")),
				"{\"payments\":[{\"method\":\"CARD\",\"amount\":" + amount + ",\"referenceNo\":\"1\"}]}"))
				.andExpect(status().isOk());
	}

	private long open() throws Exception {
		String body = mvc.perform(json(as(cashier, post("/api/orders")), "{\"type\":\"TAKEAWAY\"}"))
				.andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	private long add(long id, long itemId, int quantity) throws Exception {
		List<Number> ids = JsonPath.read(mvc.perform(json(as(cashier, post("/api/orders/" + id + "/lines")),
				"{\"menuItemId\":" + itemId + ",\"quantity\":" + quantity + "}")).andReturn().getResponse()
				.getContentAsString(), "$.lines[*].id");
		return ids.get(ids.size() - 1).longValue();
	}

	/** An item in its own category. One portion uses `cost` grams that cost Rs. 1 each. */
	private long saveItem(String category, String name, int price, int cost) {
		jdbc.update("insert into category (name) values (?)", category);
		jdbc.update("insert into ingredient (name, unit, quantity, average_cost) values (?, 'G', 10000, 1)",
				"For " + name);
		jdbc.update("""
				insert into menu_item (category_id, name, price, active)
				select id, ?, ?, true from category where name = ?""", name, price, category);
		long id = jdbc.queryForObject("select id from menu_item where name = ?", Long.class, name);
		jdbc.update("insert into recipe_line (menu_item_id, ingredient_id, quantity) select ?, id, ? from ingredient "
				+ "where name = ?", id, cost, "For " + name);
		return id;
	}

}
