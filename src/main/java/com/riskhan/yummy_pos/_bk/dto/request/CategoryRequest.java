package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
		@NotBlank(message = "Enter a name.")
		@Size(max = 100, message = "Use at most 100 characters.") String name,
		@NotNull(message = "Enter the display order.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Max(value = 9999, message = "Use at most 9999.") Integer sortOrder,
		@NotNull(message = "Select a status.") Boolean active) {
}
