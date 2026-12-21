package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DiningTableRequest(
		@NotBlank(message = "Enter a name.")
		@Size(max = 50, message = "Use at most 50 characters.") String name,
		@NotNull(message = "Enter the number of seats.")
		@Min(value = 1, message = "Use 1 or more.")
		@Max(value = 99, message = "Use at most 99.") Integer seats,
		@NotNull(message = "Select a status.") Boolean active) {
}
