package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
		@NotBlank(message = "Enter your username.") String username,
		@NotBlank(message = "Enter your password.") String password) {

	/** Keeps the password out of logs. */
	@Override
	public String toString() {
		return "LoginRequest[username=" + username + "]";
	}

}
