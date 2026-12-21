package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
		@NotBlank(message = "Enter your current password.") String currentPassword,
		@NotNull(message = "Enter a new password.")
		@Size(min = 8, max = 72, message = "Use 8 to 72 characters.") String newPassword) {

	@Override
	public String toString() {
		return "ChangePasswordRequest[]";
	}

}
