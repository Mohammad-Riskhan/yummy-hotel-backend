package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record SettingsRequest(
		@NotBlank(message = "Enter the restaurant name.")
		@Size(max = 100, message = "Use at most 100 characters.") String restaurantName,
		@Size(max = 255, message = "Use at most 255 characters.") String address,
		@Size(max = 50, message = "Use at most 50 characters.") String phone,
		@Size(max = 255, message = "Use at most 255 characters.") String billFooter,
		@NotNull(message = "Enter the discount limit.")
		@PositiveOrZero(message = "Use 0 or more.")
		@DecimalMax(value = "100", message = "Use at most 100.")
		@Digits(integer = 3, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal cashierDiscountLimit,
		@NotNull(message = "Enter the delivery charge, or 0.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Digits(integer = 6, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal deliveryCharge,
		@NotNull(message = "Select the paper width.") Integer paperWidth,
		@NotNull(message = "Select when the day starts.")
		@PositiveOrZero(message = "Use 0 or more.")
		@Max(value = 11, message = "Use at most 11.") Integer dayStartHour) {
}
