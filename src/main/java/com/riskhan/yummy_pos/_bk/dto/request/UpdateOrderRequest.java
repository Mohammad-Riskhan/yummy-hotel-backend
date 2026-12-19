package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** The version stops an old screen from overwriting newer changes. */
public record UpdateOrderRequest(
		@NotNull(message = "Reload the order and try again.") Long version,
		Long tableId,
		@Size(max = 100, message = "Use at most 100 characters.") String customerName,
		@Size(max = 30, message = "Use at most 30 characters.") String customerPhone,
		@Size(max = 255, message = "Use at most 255 characters.") String customerAddress,
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 6, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal deliveryCharge)
		implements OrderDetails {
}
