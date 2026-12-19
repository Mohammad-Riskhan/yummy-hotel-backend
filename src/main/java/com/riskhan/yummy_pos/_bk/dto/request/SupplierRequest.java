package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
		@NotBlank(message = "Enter a name.")
		@Size(max = 100, message = "Use at most 100 characters.") String name,
		@Size(max = 30, message = "Use at most 30 characters.") String phone,
		@NotNull(message = "Select a status.") Boolean active) {
}
