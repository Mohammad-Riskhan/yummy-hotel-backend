package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.enums.DiscountType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DiscountRequest(
		@NotNull(message = "Select percentage or amount.") DiscountType type,
		@NotNull(message = "Enter the discount.")
		@Positive(message = "Enter a discount above 0.")
		@Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal value,
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason,
		@Valid ApproverRequest approver) {
}
