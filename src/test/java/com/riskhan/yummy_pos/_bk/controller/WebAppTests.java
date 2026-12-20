package com.riskhan.yummy_pos._bk.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;

/** In production, the backend also serves the React app. */
@TestPropertySource(properties = "app.web.dir=./target/test-web")
class WebAppTests extends ApiTestSupport {

	@BeforeAll
	static void createWebApp() throws IOException {
		Path assets = Files.createDirectories(Path.of("target/test-web/assets"));
		Files.writeString(assets.resolve("app.js"), "script");
		Files.writeString(assets.resolveSibling("index.html"), "page");
	}

	@Test
	void pagesOpenWithoutLogin() throws Exception {
		mvc.perform(get("/")).andExpect(forwardedUrl("/index.html"));
		mvc.perform(get("/index.html")).andExpect(content().string("page"));
		mvc.perform(get("/orders/15")).andExpect(status().isOk()).andExpect(content().string("page"));
		mvc.perform(get("/assets/app.js")).andExpect(content().string("script"));
	}

	@Test
	void missingFilesAndApiAddressesDoNotReturnThePage() throws Exception {
		clearDatabase();
		User cashier = saveUser("cash", Role.CASHIER);
		mvc.perform(get("/assets/old.js")).andExpect(status().isNotFound());
		mvc.perform(get("/../local.properties")).andExpect(status().is4xxClientError());
		mvc.perform(get("/api/unknown")).andExpect(status().isUnauthorized());
		mvc.perform(as(cashier, get("/api/unknown"))).andExpect(status().isNotFound());
	}

}
