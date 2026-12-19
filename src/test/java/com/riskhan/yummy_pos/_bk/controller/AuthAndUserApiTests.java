package com.riskhan.yummy_pos._bk.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.repository.RefreshTokenRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.JwtService;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUserApiTests {

	private static final String PASSWORD = "password-1";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private RefreshTokenRepository refreshTokenRepository;
	@Autowired
	private PasswordHasher passwordHasher;
	@Autowired
	private JwtService jwtService;

	private User admin;
	private User cashier;

	@BeforeEach
	void setUp() {
		refreshTokenRepository.deleteAll();
		userRepository.deleteAll();
		admin = saveUser("boss", Role.ADMIN);
		cashier = saveUser("cash", Role.CASHIER);
	}

	@Test
	void loginReturnsTokenAndHttpOnlyCookie() throws Exception {
		login("cash", PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.user.role").value("CASHIER"))
				.andExpect(jsonPath("$.user.passwordHash").doesNotExist())
				.andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
				.andExpect(header().string("Set-Cookie", containsString("SameSite=Strict")));
	}

	@Test
	void accountLocksAfterFiveWrongPasswords() throws Exception {
		for (int i = 0; i < 4; i++) {
			login("cash", "wrong").andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		}
		login("cash", "wrong").andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
		login("cash", PASSWORD).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
	}

	@Test
	void refreshWorksUntilLogout() throws Exception {
		Cookie cookie = login("cash", PASSWORD).andReturn().getResponse().getCookie("yummy_refresh");

		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());
		mvc.perform(post("/api/auth/logout").cookie(cookie)).andExpect(status().isNoContent());
		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
	}

	@Test
	void requestsWithoutValidTokenGet401InOurFormat() throws Exception {
		mvc.perform(get("/api/users")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
		mvc.perform(get("/api/users").header("Authorization", "Bearer rubbish"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void onlyAdminsManageUsers() throws Exception {
		mvc.perform(as(cashier, get("/api/users"))).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
		mvc.perform(as(admin, get("/api/users"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void deactivatedUserIsStoppedImmediately() throws Exception {
		mvc.perform(as(cashier, get("/api/auth/me"))).andExpect(status().isOk());
		mvc.perform(json(as(admin, put("/api/users/" + cashier.getId())),
				"{\"fullName\":\"Cash\",\"role\":\"CASHIER\",\"active\":false}")).andExpect(status().isOk());
		mvc.perform(as(cashier, get("/api/auth/me"))).andExpect(status().isUnauthorized());
	}

	@Test
	void lastAdminCannotBeDeactivatedOrDemoted() throws Exception {
		for (String body : new String[] { "{\"fullName\":\"B\",\"role\":\"ADMIN\",\"active\":false}",
				"{\"fullName\":\"B\",\"role\":\"MANAGER\",\"active\":true}" }) {
			mvc.perform(json(as(admin, put("/api/users/" + admin.getId())), body))
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("LAST_ADMIN"));
		}
	}

	@Test
	void newUserMustChangePasswordFirst() throws Exception {
		mvc.perform(json(as(admin, post("/api/users")),
				"{\"username\":\"newadmin\",\"fullName\":\"New\",\"role\":\"ADMIN\",\"password\":\"temporary-1\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.mustChangePassword").value(true));
		User created = userRepository.findAll().stream()
				.filter(user -> user.getUsername().equals("newadmin")).findFirst().orElseThrow();

		mvc.perform(as(created, get("/api/users"))).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
		mvc.perform(json(as(created, post("/api/auth/change-password")),
				"{\"currentPassword\":\"temporary-1\",\"newPassword\":\"my-own-pass\"}"))
				.andExpect(status().isNoContent());
		mvc.perform(as(created, get("/api/users"))).andExpect(status().isOk());
	}

	@Test
	void invalidInputReturnsFieldErrors() throws Exception {
		mvc.perform(json(as(admin, post("/api/users")),
				"{\"username\":\"a b\",\"fullName\":\"\",\"role\":\"CASHIER\",\"password\":\"short\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.username").isNotEmpty())
				.andExpect(jsonPath("$.fieldErrors.fullName").isNotEmpty())
				.andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
		mvc.perform(json(as(admin, post("/api/users")),
				"{\"username\":\"CASH\",\"fullName\":\"C\",\"role\":\"CASHIER\",\"password\":\"password-2\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.fieldErrors.username").isNotEmpty());
	}

	@Test
	void corsAllowsOnlyTheFrontend() throws Exception {
		mvc.perform(options("/api/auth/login").header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "POST"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
		mvc.perform(options("/api/auth/login").header("Origin", "http://evil.example")
				.header("Access-Control-Request-Method", "POST"))
				.andExpect(status().isForbidden());
	}

	private User saveUser(String username, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setFullName(username);
		user.setRole(role);
		user.setPasswordHash(passwordHasher.hash("password", PASSWORD));
		user.setMustChangePassword(false);
		return userRepository.save(user);
	}

	private ResultActions login(String username, String password) throws Exception {
		return mvc.perform(json(post("/api/auth/login"),
				"{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
	}

	private MockHttpServletRequestBuilder as(User user, MockHttpServletRequestBuilder request) {
		return request.header("Authorization", "Bearer " + jwtService.createAccessToken(user.getId()));
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

}
