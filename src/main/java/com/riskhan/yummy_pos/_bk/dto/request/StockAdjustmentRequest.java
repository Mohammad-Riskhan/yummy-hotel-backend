package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** The quantity that was counted, not the difference. */
public record StockAdjustmentRequest(
		@NotNull(message = "Select an ingredient.") Long ingredientId,
		@NotNull(message = "Enter the quantity you counted.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 8, fraction = 3, message = "This number is too long.") BigDecimal countedQuantity,
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason) {
}
