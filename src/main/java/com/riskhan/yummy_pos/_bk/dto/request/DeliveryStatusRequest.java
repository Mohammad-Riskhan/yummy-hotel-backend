package com.riskhan.yummy_pos._bk.dto.request;

import com.riskhan.yummy_pos._bk.enums.DeliveryStatus;

import jakarta.validation.constraints.NotNull;

public record DeliveryStatusRequest(@NotNull(message = "Select a status.") DeliveryStatus status) {
}
