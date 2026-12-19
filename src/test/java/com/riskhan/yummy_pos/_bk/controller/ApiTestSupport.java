package com.riskhan.yummy_pos._bk.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.JwtService;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;

/** Shared helpers for API tests on the real MySQL test database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestSupport {

	static final String PASSWORD = "password-1";

	@Autowired
	MockMvc mvc;
	@Autowired
	UserRepository userRepository;
	@Autowired
	private JdbcTemplate jdbcTemplate;
	@Autowired
	private PasswordHasher passwordHasher;
	@Autowired
	private JwtService jwtService;

	/** Children come before their parents. Add each new table here. */
	void clearDatabase() {
		for (String table : List.of("approval", "payment", "order_line_ingredient", "order_line", "orders", "order_number",
				"dining_table", "stock_movement", "purchase_line", "purchase", "supplier", "recipe_line",
				"menu_item", "ingredient", "category", "refresh_token", "users")) {
			jdbcTemplate.update("delete from " + table);
		}
		setSetting("CASHIER_DISCOUNT_LIMIT", "5");
		setSetting("DAY_START_HOUR", "4");
	}

	void setSetting(String key, String value) {
		jdbcTemplate.update("update setting set setting_value = ? where setting_key = ?", value, key);
	}

	User saveUser(String username, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setFullName(username);
		user.setRole(role);
		user.setPasswordHash(passwordHasher.hash("password", PASSWORD));
		user.setMustChangePassword(false);
		return userRepository.save(user);
	}

	<B extends AbstractMockHttpServletRequestBuilder<B>> B as(User user, B request) {
		return request.header("Authorization", "Bearer " + jwtService.createAccessToken(user.getId()));
	}

	<B extends AbstractMockHttpServletRequestBuilder<B>> B json(B request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

}
