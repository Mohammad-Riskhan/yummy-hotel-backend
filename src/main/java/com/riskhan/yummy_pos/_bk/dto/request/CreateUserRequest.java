package com.riskhan.yummy_pos._bk.dto.request;

import com.riskhan.yummy_pos._bk.enums.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
		@NotNull(message = "Enter a username.")
		@Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
				message = "Use 3 to 50 letters, numbers, dots, dashes or underscores.") String username,
		@NotBlank(message = "Enter the full name.")
		@Size(max = 100, message = "Use at most 100 characters.") String fullName,
		@NotNull(message = "Select a role.") Role role,
		@NotNull(message = "Enter a password.")
		@Size(min = 8, max = 72, message = "Use 8 to 72 characters.") String password) {

	@Override
	public String toString() {
		return "CreateUserRequest[username=" + username + ", role=" + role + "]";
	}

}
