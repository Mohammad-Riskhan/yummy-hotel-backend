package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreatePurchaseRequest(
		@NotNull(message = "Select a supplier.") Long supplierId,
		@NotNull(message = "Enter the date.") LocalDate purchaseDate,
		@Size(max = 50, message = "Use at most 50 characters.") String invoiceNo,
		@NotEmpty(message = "Add at least one ingredient.")
		@Size(max = 100, message = "Use at most 100 ingredients.") List<@NotNull @Valid Line> lines) {

	/** Quantity is in the base unit. Total cost is for the whole quantity. */
	public record Line(
			@NotNull(message = "Select an ingredient.") Long ingredientId,
			@NotNull(message = "Enter the quantity.")
			@Positive(message = "Enter a quantity above 0.")
			@Digits(integer = 8, fraction = 3, message = "This number is too long.") BigDecimal quantity,
			@NotNull(message = "Enter the total cost.")
			@PositiveOrZero(message = "Use 0 or more.")
			@Digits(integer = 8, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal totalCost) {
	}

}
