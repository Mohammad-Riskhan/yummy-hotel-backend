package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.Unit;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Reorder level and cost are per base unit. Stock quantity is not changed here. */
public record IngredientRequest(
		@NotBlank(message = "Enter a name.")
		@Size(max = 100, message = "Use at most 100 characters.") String name,
		@NotNull(message = "Select a unit.") Unit unit,
		@NotNull(message = "Enter the reorder level.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 9, fraction = 3, message = "This number is too long.") BigDecimal reorderLevel,
		@NotNull(message = "Enter the cost.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 8, fraction = 6, message = "This number is too long.") BigDecimal averageCost,
		@NotNull(message = "Select a status.") Boolean active) {
}
