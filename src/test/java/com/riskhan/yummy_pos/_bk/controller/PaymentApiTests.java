package com.riskhan.yummy_pos._bk.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.util.BusinessTime;

class PaymentApiTests extends ApiTestSupport {

	private static final String GOOD_LOGIN = approver("manager", PASSWORD);

	@Autowired
	private JdbcTemplate jdbc;

	private User admin;
	private User manager;
	private User cashier;
	private long rice;
	private long juice;

	@BeforeEach
	void setUp() {
		clearDatabase();
		admin = saveUser("admin", Role.ADMIN);
		manager = saveUser("manager", Role.MANAGER);
		cashier = saveUser("cash", Role.CASHIER);
		jdbc.update("insert into category (name, sort_order, active) values ('Food', 1, true)");
		jdbc.update("""
				insert into ingredient (name, unit, quantity, reorder_level, average_cost, active)
				values ('Rice', 'G', 1000, 0, 0.5, true)""");
		rice = saveItem("Chicken Fried Rice", 1200);
		juice = saveItem("Lime Juice", 300);
	}

	@Test
	void specExampleNeedsApprovalAndIsPaidInTwoParts() throws Exception {
		long id = open();
		long riceLine = add(id, rice, 2);
		add(id, juice, 1);

		// Acceptance test 2
		discount(cashier, id, riceLine, "PERCENT", "10", "").andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("APPROVAL_REQUIRED"));
		discount(cashier, id, riceLine, "PERCENT", "10", GOOD_LOGIN).andExpect(status().isOk())
				.andExpect(jsonPath("$.lines[0].discount.amount").value(240.00))
				.andExpect(jsonPath("$.subtotal").value(2460.00));
		discount(cashier, id, null, "PERCENT", "5", "").andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("The total discount is 13.44%. The cashier limit is 5%."));
		discount(cashier, id, null, "PERCENT", "5", GOOD_LOGIN).andExpect(status().isOk())
				.andExpect(jsonPath("$.discount.amount").value(123.00))
				.andExpect(jsonPath("$.totalDiscountPercent").value(13.44))
				.andExpect(jsonPath("$.total").value(2337.00));
		assertThat(jdbc.queryForObject("""
				select count(*) from approval a join users u on u.id = a.approved_by
				where u.username = 'manager' and a.requested_by <> a.approved_by""", Integer.class)).isEqualTo(2);

		// Acceptance test 5
		pay(id, card("1000") + "," + cash("1337", "1500")).andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.payments[1].changeGiven").value(163.00))
				.andExpect(jsonPath("$.paidByName").value("cash"))
				.andExpect(jsonPath("$.lines[0].status").value("SENT"));
		// Paying sent the new lines, 3 portions of 100 g.
		assertStock("700");
	}

	@Test
	void limitIsForAllDiscountsTogether() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		// Acceptance test 3: exactly the limit
		discount(cashier, id, line, "AMOUNT", "60", "").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalDiscountPercent").value(5.00));
		discount(cashier, id, null, "AMOUNT", "0.10", "").andExpect(status().isForbidden());
		// The refused discount was not saved.
		mvc.perform(as(cashier, get("/api/orders/" + id))).andExpect(jsonPath("$.total").value(1140.00))
				.andExpect(jsonPath("$.discount").doesNotExist());

		discount(manager, id, null, "PERCENT", "50", "").andExpect(status().isOk());
		discount(cashier, id, null, "PERCENT", "40", "").andExpect(status().isOk());
		discount(cashier, id, null, "PERCENT", "45", "").andExpect(status().isForbidden());
		mvc.perform(as(cashier, delete("/api/orders/" + id + "/discount"))).andExpect(status().isOk());
		mvc.perform(as(cashier, delete("/api/orders/" + id + "/lines/" + line + "/discount")))
				.andExpect(jsonPath("$.total").value(1200.00));
	}

	@Test
	void discountValuesAreChecked() throws Exception {
		long id = open();
		add(id, rice, 1);
		discount(manager, id, null, "PERCENT", "101", "").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.value").isNotEmpty());
		discount(manager, id, null, "AMOUNT", "1200.01", "").andExpect(status().isBadRequest());
		discount(manager, id, null, "AMOUNT", "-1", "").andExpect(status().isBadRequest());
		mvc.perform(json(as(manager, put("/api/orders/" + id + "/discount")),
				"{\"type\":\"PERCENT\",\"value\":1,\"reason\":\" \"}")).andExpect(status().isBadRequest());
	}

	@Test
	void limitIsCheckedAgainAtPayment() throws Exception {
		long id = open();
		add(id, rice, 1);
		long juiceLine = add(id, juice, 1);
		discount(cashier, id, null, "AMOUNT", "75", "").andExpect(status().isOk());
		// Without the juice, Rs. 75 is 6.25% of the bill.
		mvc.perform(as(cashier, delete("/api/orders/" + id + "/lines/" + juiceLine)))
				.andExpect(jsonPath("$.total").value(1125.00));
		pay(id, cash("1125", "1125")).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("APPROVAL_REQUIRED"));
		assertStock("1000");
		mvc.perform(json(as(cashier, post("/api/orders/" + id + "/pay")),
				"{\"payments\":[" + cash("1125", "1125") + "]" + GOOD_LOGIN + "}")).andExpect(status().isOk());
	}

	@Test
	void cashierCanTakePaymentAfterAManagerGaveTheDiscount() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		discount(manager, id, line, "PERCENT", "100", "").andExpect(jsonPath("$.total").value(0.0));
		pay(id, "").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
	}

	@Test
	void lineWithAnApprovedDiscountCanBeRemoved() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		discount(manager, id, line, "PERCENT", "50", "").andExpect(status().isOk());
		mvc.perform(as(cashier, delete("/api/orders/" + id + "/lines/" + line))).andExpect(status().isOk());
		pay(id, "").andExpect(status().isConflict());
	}

	@Test
	void approverLoginIsChecked() throws Exception {
		long id = open();
		add(id, rice, 1);
		discount(cashier, id, null, "PERCENT", "20", approver("cash", PASSWORD)).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("APPROVAL_INVALID"));
		discount(cashier, id, null, "PERCENT", "20", approver("", "")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['approver.username']").isNotEmpty());
		// AUTH-3: wrong approvals count, although the discount itself is rolled back.
		for (int i = 0; i < 5; i++) {
			discount(cashier, id, null, "PERCENT", "20", approver("manager", "wrong")).andExpect(status().isForbidden())
					.andExpect(jsonPath("$.code").value("APPROVAL_INVALID"));
		}
		discount(cashier, id, null, "PERCENT", "20", GOOD_LOGIN).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Too many wrong passwords. Try again in 5 minutes."));
		assertThat(jdbc.queryForObject("select count(*) from approval", Integer.class)).isZero();
	}

	@Test
	void cashierCanVoidAndCancelWithApproval() throws Exception {
		long id = open();
		long line = add(id, rice, 1);
		add(id, juice, 1);
		mvc.perform(as(cashier, post("/api/orders/" + id + "/send"))).andExpect(status().isOk());
		assertStock("800");
		String reason = "{\"reason\":\"Mistake\",\"prepared\":false";
		String voidPath = "/api/orders/" + id + "/lines/" + line + "/void";
		mvc.perform(json(as(cashier, post(voidPath)), reason + "}")).andExpect(status().isForbidden());
		mvc.perform(json(as(cashier, post(voidPath)), reason + GOOD_LOGIN + "}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.lines[0].voidedByName").value("cash"));
		assertStock("900");
		mvc.perform(json(as(cashier, post("/api/orders/" + id + "/cancel")), reason + GOOD_LOGIN + "}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
		assertStock("1000");
	}

	@Test
	void paymentsMustMatchTheBill() throws Exception {
		long id = open();
		pay(id, "").andExpect(status().isConflict());
		add(id, rice, 1);
		pay(id, cash("1000", "1000")).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("PAYMENT_MISMATCH"));
		pay(id, card("1300")).andExpect(status().isConflict());
		pay(id, cash("1200", "1199")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['payments[0].cashReceived']").isNotEmpty());
		pay(id, cash("600", "600") + "," + cash("600", "600")).andExpect(status().isBadRequest());
		pay(id, "{\"method\":\"QR_TRANSFER\",\"amount\":1200}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['payments[0].referenceNo']").isNotEmpty());
		assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
		assertStock("1000");
	}

	@Test
	void payingTwiceSavesOnePayment() throws Exception {
		long id = open();
		add(id, rice, 1);
		// Acceptance test 6
		ExecutorService pool = Executors.newFixedThreadPool(5);
		List<Future<Integer>> clicks = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			clicks.add(pool.submit(() -> pay(id, cash("1200", "2000")).andReturn().getResponse().getStatus()));
		}
		List<Integer> results = new ArrayList<>();
		for (Future<Integer> click : clicks) {
			results.add(click.get());
		}
		pool.shutdown();
		assertThat(results).containsOnlyOnce(200).containsOnly(200, 409);
		assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isEqualTo(1);
		assertStock("900");
		discount(manager, id, null, "PERCENT", "1", "").andExpect(status().isConflict());
	}

	@Test
	void onlyManagersRefundAndOnlyOnce() throws Exception {
		long id = open();
		add(id, rice, 1);
		refund(manager, id).andExpect(status().isConflict());
		pay(id, card("1200"));
		refund(cashier, id).andExpect(status().isForbidden());
		refund(manager, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REFUNDED"))
				.andExpect(jsonPath("$.refundMethod").value("CASH")).andExpect(jsonPath("$.total").value(1200.00));
		refund(manager, id).andExpect(status().isConflict());
		assertStock("900");
	}

	@Test
	void adminChangesSettings() throws Exception {
		mvc.perform(as(cashier, get("/api/settings"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.cashierDiscountLimit").value(5));
		mvc.perform(json(as(manager, put("/api/settings")), settings(80, 4))).andExpect(status().isForbidden());
		mvc.perform(json(as(admin, put("/api/settings")), settings(70, 4))).andExpect(status().isBadRequest());
		mvc.perform(json(as(admin, put("/api/settings")), settings(80, 12))).andExpect(status().isBadRequest());
		mvc.perform(json(as(admin, put("/api/settings")), settings(80, 4))).andExpect(status().isOk())
				.andExpect(jsonPath("$.cashierDiscountLimit").value(20));

		long id = open();
		add(id, rice, 1);
		discount(cashier, id, null, "PERCENT", "20", "").andExpect(status().isOk());
		// The delivery charge comes from the settings when it is not sent.
		mvc.perform(json(as(cashier, post("/api/orders")), """
				{"type":"DELIVERY","customerName":"Ali","customerPhone":"077","customerAddress":"Main St"}"""))
				.andExpect(jsonPath("$.deliveryCharge").value(100.00));
	}

	@Test
	void businessDayStartsAtTheChosenHour() {
		LocalDate friday = LocalDate.of(2026, 12, 18);
		// 01:30 and 04:00 on Saturday in Colombo
		assertThat(BusinessTime.businessDate(Instant.parse("2026-12-18T20:00:00Z"), 4)).isEqualTo(friday);
		assertThat(BusinessTime.businessDate(Instant.parse("2026-12-18T22:30:00Z"), 4)).isEqualTo(friday.plusDays(1));
		assertThat(BusinessTime.startOf(friday, 4)).isEqualTo(Instant.parse("2026-12-17T22:30:00Z"));
	}

	private static String approver(String username, String password) {
		return ",\"approver\":{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
	}

	private String settings(int paperWidth, int dayStartHour) {
		return """
				{"restaurantName":"Yummy Restaurant","billFooter":"Thank you! Come again.","cashierDiscountLimit":20,
				"deliveryCharge":100.00,"paperWidth":%d,"dayStartHour":%d}""".formatted(paperWidth, dayStartHour);
	}

	private String cash(String amount, String received) {
		return "{\"method\":\"CASH\",\"amount\":" + amount + ",\"cashReceived\":" + received + "}";
	}

	private String card(String amount) {
		return "{\"method\":\"CARD\",\"amount\":" + amount + ",\"referenceNo\":\"458712\"}";
	}

	private ResultActions pay(long id, String parts) throws Exception {
		return mvc.perform(json(as(cashier, post("/api/orders/" + id + "/pay")), "{\"payments\":[" + parts + "]}"));
	}

	private ResultActions refund(User user, long id) throws Exception {
		return mvc.perform(json(as(user, post("/api/orders/" + id + "/refund")),
				"{\"reason\":\"Cold food\",\"method\":\"CASH\"}"));
	}

	/** lineId null is the whole bill. */
	private ResultActions discount(User user, long id, Long lineId, String type, String value, String approver)
			throws Exception {
		String path = "/api/orders/" + id + (lineId == null ? "" : "/lines/" + lineId) + "/discount";
		return mvc.perform(json(as(user, put(path)),
				"{\"type\":\"" + type + "\",\"value\":" + value + ",\"reason\":\"Regular customer\"" + approver + "}"));
	}

	private long open() throws Exception {
		return ((Number) read(mvc.perform(json(as(cashier, post("/api/orders")), "{\"type\":\"TAKEAWAY\"}")), "$.id"))
				.longValue();
	}

	private long add(long id, long itemId, int quantity) throws Exception {
		List<Number> ids = read(mvc.perform(json(as(cashier, post("/api/orders/" + id + "/lines")),
				"{\"menuItemId\":" + itemId + ",\"quantity\":" + quantity + "}")), "$.lines[*].id");
		return ids.get(ids.size() - 1).longValue();
	}

	private <T> T read(ResultActions result, String path) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
	}

	private void assertStock(String quantity) {
		assertThat(jdbc.queryForObject("select quantity from ingredient", BigDecimal.class))
				.isEqualByComparingTo(quantity);
	}

	private long saveItem(String name, int price) {
		jdbc.update("insert into menu_item (category_id, name, price, active) select id, ?, ?, true from category",
				name, price);
		long id = jdbc.queryForObject("select id from menu_item where name = ?", Long.class, name);
		jdbc.update("insert into recipe_line (menu_item_id, ingredient_id, quantity) select ?, id, 100 from ingredient",
				id);
		return id;
	}

}
