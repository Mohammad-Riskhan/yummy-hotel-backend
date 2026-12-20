package com.riskhan.yummy_pos._bk.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Cors cors, Admin admin, Images images, Web web) {

	public record Jwt(String secret, int accessMinutes, int refreshHours) {
	}

	public record Cors(List<String> allowedOrigins) {
	}

	public record Admin(String username, String password) {
	}

	public record Images(String dir) {
	}

	public record Web(String dir) {
	}

}
