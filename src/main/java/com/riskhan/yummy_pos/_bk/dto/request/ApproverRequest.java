package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.NotBlank;

/** A manager's login, sent with the cashier's request to allow it. */
public record ApproverRequest(
		@NotBlank(message = "Enter the manager's username.") String username,
		@NotBlank(message = "Enter the manager's password.") String password) {

	/** Keeps the password out of logs. */
	@Override
	public String toString() {
		return "ApproverRequest[username=" + username + "]";
	}

}
