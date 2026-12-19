package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;
import java.util.List;

import com.riskhan.yummy_pos._bk.enums.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** The amounts must add up to the total of the order. A free order has no payments. */
public record PayRequest(
		@NotNull(message = "Add a payment.")
		@Size(max = 10, message = "Use at most 10 payments.") List<@NotNull @Valid Part> payments,
		@Valid ApproverRequest approver) {

	public record Part(
			@NotNull(message = "Select a payment method.") PaymentMethod method,
			@NotNull(message = "Enter the amount.")
			@Positive(message = "Enter an amount above 0.")
			@Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal amount,
			@Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places.") BigDecimal cashReceived,
			@Size(max = 50, message = "Use at most 50 characters.") String referenceNo) {
	}

}
