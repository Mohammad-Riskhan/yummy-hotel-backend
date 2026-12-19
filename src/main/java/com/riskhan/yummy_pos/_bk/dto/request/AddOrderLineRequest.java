package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddOrderLineRequest(
		@NotNull(message = "Select an item.") Long menuItemId,
		@NotNull(message = "Enter the quantity.")
		@Min(value = 1, message = "Use 1 or more.")
		@Max(value = 999, message = "Use at most 999.") Integer quantity,
		@Size(max = 255, message = "Use at most 255 characters.") String note) {
}
