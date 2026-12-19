package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record WastageRequest(
		@NotNull(message = "Select an ingredient.") Long ingredientId,
		@NotNull(message = "Enter the quantity.")
		@Positive(message = "Enter a quantity above 0.")
		@Digits(integer = 8, fraction = 3, message = "This number is too long.") BigDecimal quantity,
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason) {
}
