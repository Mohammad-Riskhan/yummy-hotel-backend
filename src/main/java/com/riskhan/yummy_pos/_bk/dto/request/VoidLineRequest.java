package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VoidLineRequest(
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason,
		@NotNull(message = "Select whether the food was already made.") Boolean prepared,
		@Valid ApproverRequest approver) {
}
