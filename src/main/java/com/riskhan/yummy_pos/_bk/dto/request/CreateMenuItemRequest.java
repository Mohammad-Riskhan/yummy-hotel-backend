package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** New items are always inactive until they have a recipe. */
public record CreateMenuItemRequest(
		@NotNull(message = "Select a category.") Long categoryId,
		@NotBlank(message = "Enter a name.")
		@Size(max = 100, message = "Use at most 100 characters.") String name,
		@NotNull(message = "Enter the price.")
		@Positive(message = "Enter a price above 0.")
		@Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal price) {
}
