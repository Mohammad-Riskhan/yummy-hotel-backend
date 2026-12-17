package com.riskhan.yummy_pos._bk.dto.request;

import com.riskhan.yummy_pos._bk.enums.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
		@NotBlank(message = "Enter the full name.")
		@Size(max = 100, message = "Use at most 100 characters.") String fullName,
		@NotNull(message = "Select a role.") Role role,
		@NotNull(message = "Select a status.") Boolean active) {
}
