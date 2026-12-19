package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** The full recipe for one portion. It replaces the saved one. */
public record RecipeRequest(
		@NotNull(message = "Add the ingredients.")
		@Size(max = 100, message = "Use at most 100 ingredients.") List<@NotNull @Valid Line> lines) {

	public record Line(
			@NotNull(message = "Select an ingredient.") Long ingredientId,
			@NotNull(message = "Enter the quantity.")
			@Positive(message = "Enter a quantity above 0.")
			@Digits(integer = 9, fraction = 3, message = "This number is too long.") BigDecimal quantity) {
	}

}
