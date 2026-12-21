package com.riskhan.yummy_pos._bk.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.yummy_pos._bk.entity.Category;
import com.riskhan.yummy_pos._bk.entity.DiningTable;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.enums.Unit;
import com.riskhan.yummy_pos._bk.repository.CategoryRepository;
import com.riskhan.yummy_pos._bk.repository.DiningTableRepository;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.util.BusinessTime;

class OrderApiTests extends ApiTestSupport {

	private static final String TAKEAWAY = "{\"type\":\"TAKEAWAY\"}";

	@Autowired
	private CategoryRepository categoryRepository;
	@Autowired
	private IngredientRepository ingredientRepository;
	@Autowired
	private MenuItemRepository menuItemRepository;
	@Autowired
	private RecipeLineRepository recipeLineRepository;
	@Autowired
	private DiningTableRepository tableRepository;
	@Autowired
	private JdbcTemplate jdbc;

	private User manager;
	private User cashier;
	private DiningTable table1;
	private DiningTable table2;
	private Ingredient rice;
	private MenuItem friedRice;
	private MenuItem juice;

	@BeforeEach
	void setUp() {
		clearDatabase();
		manager = saveUser("manager", Role.MANAGER);
		cashier = saveUser("cash", Role.CASHIER);
		table1 = saveTable("Table 1");
		table2 = saveTable("Table 2");
		Category category = new Category();
		category.setName("Food");
		categoryRepository.save(category);
		rice = saveIngredient("Rice", Unit.G, "1000", "0.22");
		friedRice = saveItem(category, "Fried Rice", "1200", rice, "200");
		juice = saveItem(category, "Lime Juice", "300", saveIngredient("Lime", Unit.PCS, "10", "15"), "2");
	}

	@Test
	void sendingDeductsStockOnlyOnce() throws Exception {
		long id = open(TAKEAWAY);
		add(id, friedRice, 2).andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(2400.00))
				.andExpect(jsonPath("$.lines[0].status").value("NEW"));
		assertStock(rice, "1000");

		// Acceptance test 1: 2 x 200 g.
		send(id).andExpect(status().isOk())
				.andExpect(jsonPath("$.lines[0].status").value("SENT"))
				.andExpect(jsonPath("$.lines[0].lineCost").doesNotExist());
		assertStock(rice, "600");
		send(id).andExpect(status().isConflict());
		assertStock(rice, "600");
		assertThat(jdbc.queryForObject("select line_cost from order_line", BigDecimal.class))
				.isEqualByComparingTo("88.00");

		add(id, juice, 1);
		send(id).andExpect(status().isOk());
		assertStock(rice, "600");
		mvc.perform(as(manager, get("/api/stock/movements?ingredientId=" + rice.getId())))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].type").value("SALE"))
				.andExpect(jsonPath("$.items[0].quantityChange").value(-400.0))
				.andExpect(jsonPath("$.items[0].reason").value(startsWith("Order ")));
	}

	@Test
	void sameItemIsMergedUnlessTheNoteDiffersOrItWasSent() throws Exception {
		long id = open(TAKEAWAY);
		add(id, friedRice, 1);
		add(id, friedRice, 1).andExpect(jsonPath("$.lines.length()").value(1))
				.andExpect(jsonPath("$.lines[0].quantity").value(2));
		mvc.perform(json(as(cashier, post("/api/orders/" + id + "/lines")),
				"{\"menuItemId\":" + friedRice.getId() + ",\"quantity\":1,\"note\":\"less spicy\"}"))
				.andExpect(jsonPath("$.lines.length()").value(2));
		send(id);
		add(id, friedRice, 1).andExpect(jsonPath("$.lines.length()").value(3))
				.andExpect(jsonPath("$.lines[2].status").value("NEW"));
	}

	@Test
	void newLinesCanChangeButSentLinesCannot() throws Exception {
		long id = open(TAKEAWAY);
		long lineId = lineId(add(id, friedRice, 1));
		String path = "/api/orders/" + id + "/lines/" + lineId;

		mvc.perform(json(as(cashier, put(path)), "{\"quantity\":3,\"note\":\" no egg \"}"))
				.andExpect(jsonPath("$.total").value(3600.00)).andExpect(jsonPath("$.lines[0].note").value("no egg"));
		mvc.perform(json(as(cashier, put(path)), "{\"quantity\":0}")).andExpect(status().isBadRequest());
		send(id);
		mvc.perform(json(as(cashier, put(path)), "{\"quantity\":1}")).andExpect(status().isConflict());
		mvc.perform(as(cashier, delete(path))).andExpect(status().isConflict());

		long second = lineId(add(id, juice, 1));
		mvc.perform(as(cashier, delete("/api/orders/" + id + "/lines/" + second))).andExpect(status().isOk())
				.andExpect(jsonPath("$.lines.length()").value(1)).andExpect(jsonPath("$.total").value(3600.00));
	}

	@Test
	void lowStockWarnsButAllowsTheSale() throws Exception {
		long id = open(TAKEAWAY);
		add(id, friedRice, 5).andExpect(jsonPath("$.shortages.length()").value(0));
		add(id, friedRice, 1).andExpect(jsonPath("$.shortages.length()").value(1))
				.andExpect(jsonPath("$.shortages[0].ingredientName").value("Rice"))
				.andExpect(jsonPath("$.shortages[0].needed").value(1200.0));
		send(id).andExpect(status().isOk()).andExpect(jsonPath("$.shortages.length()").value(0));
		assertStock(rice, "-200");
	}

	@Test
	void voidingReturnsStockOnlyWhenNotPrepared() throws Exception {
		long id = open(TAKEAWAY);
		long first = lineId(add(id, friedRice, 1));
		send(id);
		add(id, friedRice, 2);
		long second = lineId(send(id), 1);
		assertStock(rice, "400");
		// A recipe change after sending must not change what is returned.
		jdbc.update("update recipe_line set quantity = 999 where menu_item_id = ?", friedRice.getId());

		// Acceptance test 10
		voidLine(manager, id, first, false).andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(2400.00))
				.andExpect(jsonPath("$.lines[0].status").value("VOIDED"));
		assertStock(rice, "600");
		// Acceptance test 11
		voidLine(manager, id, second, true).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0.0));
		assertStock(rice, "600");
		mvc.perform(as(manager, get("/api/stock/movements?ingredientId=" + rice.getId())))
				.andExpect(jsonPath("$.items[0].type").value("WASTAGE"))
				.andExpect(jsonPath("$.items[0].quantityChange").value(-400.0))
				.andExpect(jsonPath("$.items[1].type").value("VOID_RETURN"));
		voidLine(manager, id, second, true).andExpect(status().isConflict());
	}

	@Test
	void cashiersCannotRemoveSentItems() throws Exception {
		long id = open(TAKEAWAY);
		long lineId = lineId(add(id, friedRice, 1));
		send(id);
		voidLine(cashier, id, lineId, false).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("APPROVAL_REQUIRED"));
		cancel(cashier, id, "\"prepared\":false").andExpect(status().isForbidden());
		assertStock(rice, "800");
	}

	@Test
	void cancellingReturnsStockAndFreesTheTable() throws Exception {
		long id = open(dineIn(table1));
		add(id, friedRice, 2);
		send(id);
		cancel(manager, id, "\"prepared\":null").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.prepared").isNotEmpty());
		cancel(manager, id, "\"prepared\":false").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.total").value(2400.00))
				.andExpect(jsonPath("$.cancelledByName").value("manager"));
		assertStock(rice, "1000");
		add(id, friedRice, 1).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ORDER_NOT_OPEN"));
		open(dineIn(table1));

		long unsent = open(TAKEAWAY);
		add(unsent, juice, 1);
		cancel(cashier, unsent, "\"prepared\":null").andExpect(status().isOk());
	}

	@Test
	void tableHasOneOpenOrderAndOrdersCanMove() throws Exception {
		long id = open(dineIn(table1));
		// Acceptance test 13
		create(dineIn(table1)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TABLE_OCCUPIED"));
		mvc.perform(as(cashier, get("/api/tables"))).andExpect(jsonPath("$[0].openOrderId").value(id))
				.andExpect(jsonPath("$[1].openOrderId").doesNotExist());

		moveTo(id, table2, 0).andExpect(status().isOk()).andExpect(jsonPath("$.tableName").value("Table 2"))
				.andExpect(jsonPath("$.version").value(1));
		// An old screen still has version 0.
		moveTo(id, table1, 0).andExpect(status().isConflict());
		long other = open(dineIn(table1));
		moveTo(other, table2, 0).andExpect(status().isConflict());
	}

	@Test
	void detailsDependOnTheOrderType() throws Exception {
		create("{\"type\":\"DINE_IN\"}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.tableId").isNotEmpty());
		create("{\"type\":\"DELIVERY\",\"customerName\":\"Ali\",\"customerPhone\":\"077\"}")
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.customerAddress").isNotEmpty());
		create("{\"type\":\"TAKEAWAY\",\"deliveryCharge\":100}").andExpect(jsonPath("$.deliveryCharge").value(0));

		long id = open("{\"type\":\"DELIVERY\",\"customerName\":\"Ali\",\"customerPhone\":\"0771234567\","
				+ "\"customerAddress\":\"Main St\",\"deliveryCharge\":250}");
		add(id, friedRice, 1).andExpect(jsonPath("$.subtotal").value(1200.00))
				.andExpect(jsonPath("$.total").value(1450.00))
				.andExpect(jsonPath("$.deliveryStatus").value("PENDING"));
		mvc.perform(json(as(cashier, put("/api/orders/" + id + "/delivery-status")),
				"{\"status\":\"OUT_FOR_DELIVERY\"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.deliveryStatus").value("OUT_FOR_DELIVERY"));
	}

	@Test
	void priceChangesDoNotAlterExistingLines() throws Exception {
		long id = open(TAKEAWAY);
		add(id, friedRice, 1);
		jdbc.update("update menu_item set price = 1500, name = 'New name' where id = ?", friedRice.getId());
		mvc.perform(as(cashier, get("/api/orders/" + id))).andExpect(jsonPath("$.total").value(1200.00))
				.andExpect(jsonPath("$.lines[0].itemName").value("Fried Rice"));
		add(id, friedRice, 1).andExpect(jsonPath("$.lines.length()").value(2))
				.andExpect(jsonPath("$.total").value(2700.00));
		jdbc.update("update menu_item set active = false where id = ?", friedRice.getId());
		add(id, friedRice, 1).andExpect(status().isConflict());
	}

	@Test
	void ordersCanBeSearched() throws Exception {
		open(dineIn(table1));
		open("{\"type\":\"TAKEAWAY\",\"customerName\":\"Nimal\"}");
		cancel(cashier, open(TAKEAWAY), "\"prepared\":null");
		String today = businessDay().toString();

		expectCount("", 3);
		expectCount("?status=OPEN", 2);
		expectCount("?type=DINE_IN&status=OPEN", 1);
		expectCount("?search=nimal", 1);
		expectCount("?search=" + DateTimeFormatter.BASIC_ISO_DATE.format(businessDay()) + "-003", 1);
		expectCount("?from=" + today + "&to=" + today, 3);
		expectCount("?to=" + businessDay().minusDays(1), 0);
		mvc.perform(as(cashier, get("/api/orders?status=WRONG"))).andExpect(status().isBadRequest());
	}

	@Test
	void simultaneousOrdersGetDifferentNumbersAndOneTable() throws Exception {
		List<Integer> takeaways = runTogether(12, () -> create(TAKEAWAY).andReturn().getResponse().getStatus());
		assertThat(takeaways).containsOnly(201);
		assertThat(jdbc.queryForObject("select max(order_no) from orders", String.class)).endsWith("-012");

		List<Integer> dineIns = runTogether(6, () -> create(dineIn(table1)).andReturn().getResponse().getStatus());
		assertThat(dineIns).containsOnlyOnce(201).containsOnly(201, 409);
	}

	@Test
	void simultaneousSendsDeductEverySaleOnce() throws Exception {
		long id = open(TAKEAWAY);
		add(id, friedRice, 1);
		assertThat(runTogether(5, () -> send(id).andReturn().getResponse().getStatus()))
				.containsOnlyOnce(200).containsOnly(200, 409);
		assertStock(rice, "800");

		List<Integer> results = runTogether(8, () -> {
			long other = open(TAKEAWAY);
			add(other, friedRice, 1);
			add(other, juice, 1);
			return send(other).andReturn().getResponse().getStatus();
		});
		assertThat(results).containsOnly(200);
		assertStock(rice, "-800");
	}

	@Test
	void managersSetUpTables() throws Exception {
		String body = "{\"name\":\"Garden\",\"seats\":6,\"active\":true}";
		mvc.perform(json(as(cashier, post("/api/tables")), body)).andExpect(status().isForbidden());
		mvc.perform(json(as(manager, post("/api/tables")), body)).andExpect(status().isCreated());
		mvc.perform(json(as(manager, post("/api/tables")), body)).andExpect(status().isConflict());
		open(dineIn(table1));
		mvc.perform(json(as(manager, put("/api/tables/" + table1.getId())),
				"{\"name\":\"Table 1\",\"seats\":4,\"active\":false}")).andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.active").isNotEmpty());
	}

	private LocalDate businessDay() {
		return BusinessTime.businessDate(Instant.now(), 4);
	}

	private <T> List<T> runTogether(int times, Callable<T> task) throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(8);
		try {
			List<Future<T>> futures = new ArrayList<>();
			for (int i = 0; i < times; i++) {
				futures.add(pool.submit(task));
			}
			List<T> results = new ArrayList<>();
			for (Future<T> future : futures) {
				results.add(future.get());
			}
			return results;
		}
		finally {
			pool.shutdownNow();
		}
	}

	private void expectCount(String query, int count) throws Exception {
		mvc.perform(as(cashier, get("/api/orders" + query))).andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(count));
	}

	private ResultActions create(String body) throws Exception {
		return mvc.perform(json(as(cashier, post("/api/orders")), body));
	}

	private long open(String body) throws Exception {
		String response = create(body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(response, "$.id")).longValue();
	}

	private String dineIn(DiningTable table) {
		return "{\"type\":\"DINE_IN\",\"tableId\":" + table.getId() + "}";
	}

	private ResultActions add(long orderId, MenuItem item, int quantity) throws Exception {
		return mvc.perform(json(as(cashier, post("/api/orders/" + orderId + "/lines")),
				"{\"menuItemId\":" + item.getId() + ",\"quantity\":" + quantity + "}"));
	}

	private ResultActions send(long orderId) throws Exception {
		return mvc.perform(as(cashier, post("/api/orders/" + orderId + "/send")));
	}

	private ResultActions voidLine(User user, long orderId, long lineId, boolean prepared) throws Exception {
		return mvc.perform(json(as(user, post("/api/orders/" + orderId + "/lines/" + lineId + "/void")),
				"{\"reason\":\"Wrong item\",\"prepared\":" + prepared + "}"));
	}

	private ResultActions cancel(User user, long orderId, String prepared) throws Exception {
		return mvc.perform(json(as(user, post("/api/orders/" + orderId + "/cancel")),
				"{\"reason\":\"Customer left\"," + prepared + "}"));
	}

	private ResultActions moveTo(long orderId, DiningTable table, int version) throws Exception {
		return mvc.perform(json(as(cashier, put("/api/orders/" + orderId)),
				"{\"version\":" + version + ",\"tableId\":" + table.getId() + "}"));
	}

	private long lineId(ResultActions result) throws Exception {
		return lineId(result, 0);
	}

	private long lineId(ResultActions result, int index) throws Exception {
		String body = result.andReturn().getResponse().getContentAsString();
		List<Number> ids = JsonPath.read(body, "$.lines[*].id");
		return ids.get(index == 0 ? ids.size() - 1 : index).longValue();
	}

	private void assertStock(Ingredient ingredient, String quantity) {
		assertThat(ingredientRepository.findById(ingredient.getId()).orElseThrow().getQuantity())
				.isEqualByComparingTo(quantity);
	}

	private DiningTable saveTable(String name) {
		DiningTable table = new DiningTable();
		table.setName(name);
		table.setSeats(4);
		return tableRepository.save(table);
	}

	private Ingredient saveIngredient(String name, Unit unit, String quantity, String cost) {
		Ingredient ingredient = new Ingredient();
		ingredient.setName(name);
		ingredient.setUnit(unit);
		ingredient.setQuantity(new BigDecimal(quantity));
		ingredient.setAverageCost(new BigDecimal(cost));
		return ingredientRepository.save(ingredient);
	}

	private MenuItem saveItem(Category category, String name, String price, Ingredient ingredient, String quantity) {
		MenuItem item = new MenuItem();
		item.setCategory(category);
		item.setName(name);
		item.setPrice(new BigDecimal(price));
		item.setActive(true);
		menuItemRepository.save(item);
		RecipeLine line = new RecipeLine();
		line.setMenuItem(item);
		line.setIngredient(ingredient);
		line.setQuantity(new BigDecimal(quantity));
		recipeLineRepository.save(line);
		return item;
	}

}
