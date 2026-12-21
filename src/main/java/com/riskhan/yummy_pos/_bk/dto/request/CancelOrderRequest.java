package com.riskhan.yummy_pos._bk.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** `prepared` and `approver` are needed only when lines were already sent to the kitchen. */
public record CancelOrderRequest(
		@NotBlank(message = "Enter a reason.")
		@Size(max = 255, message = "Use at most 255 characters.") String reason,
		Boolean prepared,
		@Valid ApproverRequest approver) {
}
