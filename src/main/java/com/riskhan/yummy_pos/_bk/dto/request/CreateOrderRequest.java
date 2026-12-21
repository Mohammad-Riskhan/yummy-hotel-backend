package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.OrderType;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
		@NotNull(message = "Select an order type.") OrderType type,
		Long tableId,
		@Size(max = 100, message = "Use at most 100 characters.") String customerName,
		@Size(max = 30, message = "Use at most 30 characters.") String customerPhone,
		@Size(max = 255, message = "Use at most 255 characters.") String customerAddress,
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 6, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal deliveryCharge)
		implements OrderDetails {
}
