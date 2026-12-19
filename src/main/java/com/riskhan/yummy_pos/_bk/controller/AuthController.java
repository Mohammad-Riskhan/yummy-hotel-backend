package com.riskhan.yummy_pos._bk.controller;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.config.AppProperties;
import com.riskhan.yummy_pos._bk.dto.request.ChangePasswordRequest;
import com.riskhan.yummy_pos._bk.dto.request.LoginRequest;
import com.riskhan.yummy_pos._bk.dto.response.AuthResponse;
import com.riskhan.yummy_pos._bk.dto.response.UserResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private static final String REFRESH_COOKIE = "yummy_refresh";

	private final AuthService authService;
	private final AppProperties properties;

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		AuthService.LoginResult result = authService.login(request);
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE,
						cookie(result.refreshToken(), Duration.ofHours(properties.jwt().refreshHours())))
				.body(result.response());
	}

	@PostMapping("/refresh")
	public AuthResponse refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
		return authService.refresh(refreshToken);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
		authService.logout(refreshToken);
		return noContentAndClearCookie();
	}

	@GetMapping("/me")
	public UserResponse me(@AuthenticationPrincipal AuthUser user) {
		return authService.me(user.id());
	}

	@PostMapping("/change-password")
	public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthUser user,
			@Valid @RequestBody ChangePasswordRequest request) {
		authService.changePassword(user.id(), request);
		return noContentAndClearCookie();
	}

	private ResponseEntity<Void> noContentAndClearCookie() {
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
	}

	/** Not marked Secure, because the app runs on http://localhost only. */
	private String cookie(String value, Duration maxAge) {
		return ResponseCookie.from(REFRESH_COOKIE, value)
				.httpOnly(true)
				.sameSite("Strict")
				.path("/api/auth")
				.maxAge(maxAge)
				.build()
				.toString();
	}

}
