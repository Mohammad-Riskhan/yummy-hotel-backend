package com.riskhan.yummy_pos._bk.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.Supplier;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.enums.Unit;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.PurchaseRepository;
import com.riskhan.yummy_pos._bk.repository.StockMovementRepository;
import com.riskhan.yummy_pos._bk.repository.SupplierRepository;
import com.riskhan.yummy_pos._bk.util.BusinessTime;

class StockApiTests extends ApiTestSupport {

	@Autowired
	private IngredientRepository ingredientRepository;
	@Autowired
	private SupplierRepository supplierRepository;
	@Autowired
	private PurchaseRepository purchaseRepository;
	@Autowired
	private StockMovementRepository movementRepository;

	private User manager;
	private User cashier;
	private Supplier supplier;
	private Ingredient rice;
	private Ingredient egg;

	@BeforeEach
	void setUp() {
		clearDatabase();
		manager = saveUser("manager", Role.MANAGER);
		cashier = saveUser("cash", Role.CASHIER);
		supplier = new Supplier();
		supplier.setName("Keells");
		supplierRepository.save(supplier);
		rice = saveIngredient("Rice", Unit.G, "10000", "5000", "0.2");
		egg = saveIngredient("Egg", Unit.PCS, "0", "10", "45");
	}

	@Test
	void purchaseAddsStockAndUpdatesAverageCost() throws Exception {
		// Acceptance test 8: 10 kg at Rs. 200, then 5 kg for Rs. 1,300 gives Rs. 220 per kg.
		buy(line(rice, "5000", "1300"), line(egg, "30", "1500"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.totalCost").value(2800.00))
				.andExpect(jsonPath("$.supplierName").value("Keells"))
				.andExpect(jsonPath("$.lines.length()").value(2));

		assertStock(rice, "15000", "0.22");
		// No stock before, so the old cost of 45 is not mixed in.
		assertStock(egg, "30", "50");
		mvc.perform(as(manager, get("/api/stock/movements?ingredientId=" + rice.getId())))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].type").value("PURCHASE"))
				.andExpect(jsonPath("$.items[0].quantityChange").value(5000.0))
				.andExpect(jsonPath("$.items[0].quantityAfter").value(15000.0))
				.andExpect(jsonPath("$.items[0].unitCost").value(0.26))
				.andExpect(jsonPath("$.items[0].userName").value("manager"));
	}

	@Test
	void purchaseAfterNegativeStockUsesNewCost() throws Exception {
		Ingredient oil = saveIngredient("Oil", Unit.ML, "-500", "0", "0.9");
		buy(line(oil, "2000", "2000")).andExpect(status().isCreated());
		assertStock(oil, "1500", "1");
	}

	@Test
	void failedPurchaseSavesNothing() throws Exception {
		buy(line(rice, "5000", "1300"), line(rice, "1", "1")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['lines[1].ingredientId']").value(containsString("already")));
		buy().andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.lines").isNotEmpty());
		buy(line(rice, "0", "-1")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['lines[0].quantity']").isNotEmpty())
				.andExpect(jsonPath("$.fieldErrors['lines[0].totalCost']").isNotEmpty());
		buyOn(BusinessTime.today().plusDays(1).toString(), line(rice, "1", "1")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.purchaseDate").isNotEmpty());
		supplier.setActive(false);
		supplierRepository.save(supplier);
		buy(line(rice, "1", "1")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.supplierId").isNotEmpty());

		assertStock(rice, "10000", "0.2");
		assertThat(purchaseRepository.count()).isZero();
		assertThat(movementRepository.count()).isZero();
	}

	@Test
	void purchasesAreListedNewestFirst() throws Exception {
		buyOn(BusinessTime.today().minusDays(3).toString(), line(rice, "1", "1"));
		buy(line(egg, "2", "90.50"));

		mvc.perform(as(manager, get("/api/purchases"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.hasMore").value(false))
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[0].totalCost").value(90.50));
		Long id = purchaseRepository.findAll().get(0).getId();
		mvc.perform(as(manager, get("/api/purchases/" + id)))
				.andExpect(jsonPath("$.lines[0].ingredientName").value("Rice"));
	}

	@Test
	void simultaneousPurchasesAreAllCounted() throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(8);
		try {
			List<Future<Integer>> results = new ArrayList<>();
			for (int i = 0; i < 16; i++) {
				// The two line orders would deadlock without locking in ID order.
				String[] lines = { line(rice, "100", "20"), line(egg, "1", "45") };
				String[] ordered = i % 2 == 0 ? lines : new String[] { lines[1], lines[0] };
				results.add(pool.submit(() -> buy(ordered).andReturn().getResponse().getStatus()));
			}
			for (Future<Integer> result : results) {
				assertThat(result.get()).isEqualTo(201);
			}
		}
		finally {
			pool.shutdownNow();
		}
		assertStock(rice, "11600", "0.2");
		assertStock(egg, "16", "45");
		assertThat(movementRepository.count()).isEqualTo(32);
	}

	@Test
	void wastageReducesStockButNotCost() throws Exception {
		change("wastage", rice, "quantity", "2500", "Wet bag").andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(7500.0));
		assertStock(rice, "7500", "0.2");
		mvc.perform(as(manager, get("/api/stock/movements")))
				.andExpect(jsonPath("$.items[0].type").value("WASTAGE"))
				.andExpect(jsonPath("$.items[0].quantityChange").value(-2500.0))
				.andExpect(jsonPath("$.items[0].unitCost").value(0.2))
				.andExpect(jsonPath("$.items[0].reason").value("Wet bag"));
		change("wastage", rice, "quantity", "1", " ").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.reason").isNotEmpty());
	}

	@Test
	void adjustmentSetsTheCountedQuantity() throws Exception {
		change("adjustments", rice, "countedQuantity", "9200", "Monthly count").andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(9200.0));
		mvc.perform(as(manager, get("/api/stock/movements")))
				.andExpect(jsonPath("$.items[0].type").value("ADJUSTMENT"))
				.andExpect(jsonPath("$.items[0].quantityChange").value(-800.0));
		change("adjustments", rice, "countedQuantity", "9200", "Again").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.countedQuantity").isNotEmpty());
	}

	@Test
	void lowStockListsOutFirstAndHidesCost() throws Exception {
		mvc.perform(as(cashier, get("/api/stock/low"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
		// Acceptance test 7: exactly the reorder level counts as low.
		change("adjustments", rice, "countedQuantity", "5000", "Count");
		mvc.perform(as(cashier, get("/api/stock/low")))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].name").value("Egg"))
				.andExpect(jsonPath("$[0].stockStatus").value("OUT"))
				.andExpect(jsonPath("$[1].name").value("Rice"))
				.andExpect(jsonPath("$[1].stockStatus").value("LOW"))
				.andExpect(jsonPath("$[1].averageCost").doesNotExist());
	}

	@Test
	void editingAnIngredientKeepsItsStock() throws Exception {
		updateIngredient(rice, "0.2").andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(10000.0));
		updateIngredient(rice, "0.3").andExpect(status().isConflict());
		// A missing cost can be filled in even with stock on hand.
		Ingredient salt = saveIngredient("Salt", Unit.G, "1000", "0", "0");
		updateIngredient(salt, "0.1").andExpect(status().isOk());
		assertStock(salt, "1000", "0.1");
	}

	@Test
	void suppliersHaveUniqueNames() throws Exception {
		mvc.perform(json(as(manager, post("/api/suppliers")), "{\"name\":\"Cargills\",\"phone\":\" \",\"active\":true}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.phone").doesNotExist());
		mvc.perform(json(as(manager, post("/api/suppliers")), "{\"name\":\"keells \",\"active\":true}"))
				.andExpect(status().isConflict()).andExpect(jsonPath("$.fieldErrors.name").isNotEmpty());
		mvc.perform(json(as(manager, put("/api/suppliers/" + supplier.getId())),
				"{\"name\":\"Keells\",\"phone\":\"0112303500\",\"active\":false}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
	}

	@Test
	void cashiersSeeOnlyLowStock() throws Exception {
		for (String path : new String[] { "/api/suppliers", "/api/purchases", "/api/stock/movements" }) {
			mvc.perform(as(cashier, get(path))).andExpect(status().isForbidden());
		}
		for (String path : new String[] { "wastage", "adjustments" }) {
			mvc.perform(json(as(cashier, post("/api/stock/" + path)), "{\"ingredientId\":" + rice.getId()
					+ ",\"quantity\":1,\"countedQuantity\":1,\"reason\":\"x\"}")).andExpect(status().isForbidden());
		}
		assertStock(rice, "10000", "0.2");
	}

	private Ingredient saveIngredient(String name, Unit unit, String quantity, String reorderLevel, String cost) {
		Ingredient ingredient = new Ingredient();
		ingredient.setName(name);
		ingredient.setUnit(unit);
		ingredient.setQuantity(new BigDecimal(quantity));
		ingredient.setReorderLevel(new BigDecimal(reorderLevel));
		ingredient.setAverageCost(new BigDecimal(cost));
		return ingredientRepository.save(ingredient);
	}

	private void assertStock(Ingredient ingredient, String quantity, String averageCost) {
		Ingredient saved = ingredientRepository.findById(ingredient.getId()).orElseThrow();
		assertThat(saved.getQuantity()).isEqualByComparingTo(quantity);
		assertThat(saved.getAverageCost()).isEqualByComparingTo(averageCost);
	}

	private String line(Ingredient ingredient, String quantity, String totalCost) {
		return "{\"ingredientId\":" + ingredient.getId() + ",\"quantity\":" + quantity + ",\"totalCost\":"
				+ totalCost + "}";
	}

	private ResultActions buy(String... lines) throws Exception {
		return buyOn(BusinessTime.today().toString(), lines);
	}

	private ResultActions buyOn(String date, String... lines) throws Exception {
		return mvc.perform(json(as(manager, post("/api/purchases")),
				"{\"supplierId\":" + supplier.getId() + ",\"purchaseDate\":\"" + date
						+ "\",\"invoiceNo\":\"A-1\",\"lines\":[" + String.join(",", lines) + "]}"));
	}

	private ResultActions change(String path, Ingredient ingredient, String field, String quantity, String reason)
			throws Exception {
		return mvc.perform(json(as(manager, post("/api/stock/" + path)), "{\"ingredientId\":" + ingredient.getId()
				+ ",\"" + field + "\":" + quantity + ",\"reason\":\"" + reason + "\"}"));
	}

	private ResultActions updateIngredient(Ingredient ingredient, String cost) throws Exception {
		return mvc.perform(json(as(manager, put("/api/ingredients/" + ingredient.getId())),
				"{\"name\":\"" + ingredient.getName() + "\",\"unit\":\"" + ingredient.getUnit()
						+ "\",\"reorderLevel\":5000,\"averageCost\":" + cost + ",\"active\":true}"));
	}

}
