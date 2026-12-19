package com.riskhan.yummy_pos._bk.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.yummy_pos._bk.entity.Category;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.enums.Unit;
import com.riskhan.yummy_pos._bk.repository.CategoryRepository;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;

class MenuApiTests extends ApiTestSupport {

	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3, 4 };

	@Autowired
	private CategoryRepository categoryRepository;
	@Autowired
	private IngredientRepository ingredientRepository;
	@Autowired
	private MenuItemRepository menuItemRepository;
	@Autowired
	private RecipeLineRepository recipeLineRepository;

	private User manager;
	private User cashier;
	private Category rice;
	private Ingredient rawRice;
	private Ingredient egg;
	private MenuItem friedRice;

	@BeforeEach
	void setUp() {
		recipeLineRepository.deleteAll();
		menuItemRepository.deleteAll();
		ingredientRepository.deleteAll();
		categoryRepository.deleteAll();
		deleteUsers();
		manager = saveUser("manager", Role.MANAGER);
		cashier = saveUser("cash", Role.CASHIER);

		rice = new Category();
		rice.setName("Rice");
		categoryRepository.save(rice);
		rawRice = saveIngredient("Raw rice", Unit.G, "0.220000");
		egg = saveIngredient("Egg", Unit.PCS, "45");
		friedRice = new MenuItem();
		friedRice.setCategory(rice);
		friedRice.setName("Fried Rice");
		friedRice.setPrice(new BigDecimal("1200.00"));
		menuItemRepository.save(friedRice);
	}

	@Test
	void newItemNeedsRecipeBeforeActivation() throws Exception {
		String created = mvc.perform(json(as(manager, post("/api/menu-items")),
				"{\"categoryId\":" + rice.getId() + ",\"name\":\" Egg Rice \",\"price\":800}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Egg Rice"))
				.andExpect(jsonPath("$.active").value(false))
				.andExpect(jsonPath("$.recipeCost").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		long id = ((Number) JsonPath.read(created, "$.id")).longValue();

		updateItem(id, true).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("RECIPE_REQUIRED"));
		saveRecipe(id, line(egg, "2")).andExpect(status().isOk());
		updateItem(id, true).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void managersSeeCostAndProfit() throws Exception {
		// 200 g x 0.22 + 2 x 45 = 134.00
		saveRecipe(friedRice.getId(), line(rawRice, "200"), line(egg, "2")).andExpect(status().isOk());

		mvc.perform(as(manager, get("/api/menu-items"))).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].recipeCost").value(134.00))
				.andExpect(jsonPath("$[0].profit").value(1066.00))
				.andExpect(jsonPath("$[0].marginPercent").value(88.83))
				.andExpect(jsonPath("$[0].costComplete").value(true));
	}

	@Test
	void itemsWithUncostedIngredientsAreFlagged() throws Exception {
		Ingredient salt = saveIngredient("Salt", Unit.G, "0");
		saveRecipe(friedRice.getId(), line(egg, "1"), line(salt, "5"));

		mvc.perform(as(manager, get("/api/menu-items")))
				.andExpect(jsonPath("$[0].costComplete").value(false));
	}

	@Test
	void cashiersSeeOnlySellableItemsWithoutCost() throws Exception {
		mvc.perform(as(cashier, get("/api/menu-items"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		activateFriedRice();
		mvc.perform(as(cashier, get("/api/menu-items")))
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].price").value(1200.00))
				.andExpect(jsonPath("$[0].recipeCost").doesNotExist())
				.andExpect(jsonPath("$[0].profit").doesNotExist())
				.andExpect(jsonPath("$[0].costComplete").doesNotExist());

		rice.setActive(false);
		categoryRepository.save(rice);
		mvc.perform(as(cashier, get("/api/menu-items"))).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void cashiersCannotManageMenuOrSeeIngredients() throws Exception {
		String item = "/api/menu-items/" + friedRice.getId();
		mvc.perform(as(cashier, get("/api/ingredients"))).andExpect(status().isForbidden());
		mvc.perform(as(cashier, get(item + "/recipe"))).andExpect(status().isForbidden());
		mvc.perform(as(cashier, delete(item + "/image"))).andExpect(status().isForbidden());
		mvc.perform(json(as(cashier, post("/api/categories")),
				"{\"name\":\"Kottu\",\"sortOrder\":1,\"active\":true}")).andExpect(status().isForbidden());
		mvc.perform(json(as(cashier, put(item)), itemBody(true))).andExpect(status().isForbidden());
		mvc.perform(as(cashier, get("/api/categories"))).andExpect(status().isOk());
	}

	@Test
	void recipeIsReplacedAsAWhole() throws Exception {
		saveRecipe(friedRice.getId(), line(rawRice, "200"), line(egg, "2"));
		Ingredient oil = saveIngredient("Oil", Unit.ML, "0.9");

		saveRecipe(friedRice.getId(), line(egg, "3"), line(oil, "12.5")).andExpect(status().isOk());
		mvc.perform(as(manager, get("/api/menu-items/" + friedRice.getId() + "/recipe")))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].ingredientName").value("Egg"))
				.andExpect(jsonPath("$[0].quantity").value(3.0))
				.andExpect(jsonPath("$[1].ingredientName").value("Oil"))
				.andExpect(jsonPath("$[1].quantity").value(12.5));
	}

	@Test
	void wrongRecipeLinesAreRejected() throws Exception {
		saveRecipe(friedRice.getId(), line(egg, "1"), line(egg, "2")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['lines[1].ingredientId']").value(containsString("already")));
		saveRecipe(friedRice.getId(), line(egg, "0")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['lines[0].quantity']").isNotEmpty());
		saveRecipe(friedRice.getId(), "{\"ingredientId\":999999,\"quantity\":1}").andExpect(status().isBadRequest());
		egg.setActive(false);
		ingredientRepository.save(egg);
		saveRecipe(friedRice.getId(), line(egg, "1")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors['lines[0].ingredientId']").value(containsString("inactive")));
	}

	@Test
	void activeItemKeepsItsRecipe() throws Exception {
		activateFriedRice();
		saveRecipe(friedRice.getId()).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("RECIPE_REQUIRED"));
		updateIngredient(egg, "PCS", "45", false).andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.active").value(containsString("Fried Rice")));
	}

	@Test
	void unitIsFixedOnceUsed() throws Exception {
		updateIngredient(egg, "G", "45", true).andExpect(status().isOk());
		updateIngredient(egg, "PCS", "45", true).andExpect(status().isOk());
		saveRecipe(friedRice.getId(), line(egg, "1"));
		updateIngredient(egg, "G", "45", true).andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.unit").isNotEmpty());
	}

	@Test
	void costIsFixedWhileInStock() throws Exception {
		updateIngredient(egg, "PCS", "50", true).andExpect(status().isOk())
				.andExpect(jsonPath("$.averageCost").value(50.0));
		egg = ingredientRepository.findById(egg.getId()).orElseThrow();
		egg.setQuantity(BigDecimal.TEN);
		ingredientRepository.save(egg);

		updateIngredient(egg, "PCS", "50", true).andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(10.0));
		updateIngredient(egg, "PCS", "60", true).andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.averageCost").isNotEmpty());
	}

	@Test
	void namesAreUnique() throws Exception {
		mvc.perform(json(as(manager, post("/api/categories")),
				"{\"name\":\" rice \",\"sortOrder\":1,\"active\":true}")).andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.name").isNotEmpty());
		mvc.perform(json(as(manager, put("/api/categories/" + rice.getId())),
				"{\"name\":\"Rice\",\"sortOrder\":5,\"active\":true}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.sortOrder").value(5));
		mvc.perform(json(as(manager, post("/api/ingredients")),
				"{\"name\":\"EGG\",\"unit\":\"PCS\",\"reorderLevel\":0,\"averageCost\":0,\"active\":true}"))
				.andExpect(status().isConflict());
	}

	@Test
	void pricesAreValidated() throws Exception {
		for (String price : new String[] { "0", "-5", "10.555", "null" }) {
			mvc.perform(json(as(manager, post("/api/menu-items")),
					"{\"categoryId\":" + rice.getId() + ",\"name\":\"X\",\"price\":" + price + "}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.fieldErrors.price").isNotEmpty());
		}
	}

	@Test
	void imageCanBeAddedReplacedAndRemoved() throws Exception {
		String first = uploadImage();
		mvc.perform(get("/api/menu-images/" + first)).andExpect(status().isOk())
				.andExpect(content().contentType("image/png")).andExpect(content().bytes(PNG));

		String second = uploadImage();
		mvc.perform(get("/api/menu-images/" + first)).andExpect(status().isNotFound());
		mvc.perform(as(manager, delete("/api/menu-items/" + friedRice.getId() + "/image")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.imagePath").doesNotExist());
		mvc.perform(get("/api/menu-images/" + second)).andExpect(status().isNotFound());
	}

	@Test
	void onlyImagesAreAccepted() throws Exception {
		mvc.perform(as(manager, multipart("/api/menu-items/" + friedRice.getId() + "/image")
				.file(new MockMultipartFile("file", "photo.png", "image/png", "<html>".getBytes()))))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.file").isNotEmpty());
		mvc.perform(get("/api/menu-images/application.properties")).andExpect(status().isNotFound());
	}

	private String uploadImage() throws Exception {
		String body = mvc.perform(as(manager, multipart("/api/menu-items/" + friedRice.getId() + "/image")
				.file(new MockMultipartFile("file", "photo.png", "image/png", PNG))))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.imagePath");
	}

	private Ingredient saveIngredient(String name, Unit unit, String cost) {
		Ingredient ingredient = new Ingredient();
		ingredient.setName(name);
		ingredient.setUnit(unit);
		ingredient.setAverageCost(new BigDecimal(cost));
		return ingredientRepository.save(ingredient);
	}

	private void activateFriedRice() throws Exception {
		saveRecipe(friedRice.getId(), line(egg, "2")).andExpect(status().isOk());
		updateItem(friedRice.getId(), true).andExpect(status().isOk());
	}

	private String line(Ingredient ingredient, String quantity) {
		return "{\"ingredientId\":" + ingredient.getId() + ",\"quantity\":" + quantity + "}";
	}

	private ResultActions saveRecipe(long itemId, String... lines) throws Exception {
		return mvc.perform(json(as(manager, put("/api/menu-items/" + itemId + "/recipe")),
				"{\"lines\":[" + String.join(",", lines) + "]}"));
	}

	private String itemBody(boolean active) {
		return "{\"categoryId\":" + rice.getId() + ",\"name\":\"Fried Rice\",\"price\":1200,\"active\":" + active + "}";
	}

	private ResultActions updateItem(long id, boolean active) throws Exception {
		return mvc.perform(json(as(manager, put("/api/menu-items/" + id)), itemBody(active)));
	}

	private ResultActions updateIngredient(Ingredient ingredient, String unit, String cost, boolean active)
			throws Exception {
		return mvc.perform(json(as(manager, put("/api/ingredients/" + ingredient.getId())),
				"{\"name\":\"" + ingredient.getName() + "\",\"unit\":\"" + unit
						+ "\",\"reorderLevel\":10,\"averageCost\":" + cost + ",\"active\":" + active + "}"));
	}

}
