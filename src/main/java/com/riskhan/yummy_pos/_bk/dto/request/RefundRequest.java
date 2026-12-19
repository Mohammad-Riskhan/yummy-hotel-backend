package com.riskhan.yummy_pos._bk.dto.request;

import com.riskhan.yummy_pos._bk.enums.PaymentMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RefundRequest(
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason,
		@NotNull(message = "Select how the money is returned.") PaymentMethod method) {
}
