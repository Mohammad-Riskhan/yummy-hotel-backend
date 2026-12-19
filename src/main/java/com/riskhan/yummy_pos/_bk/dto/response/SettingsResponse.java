package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

/**
 * @param dayStartHour the business day runs from this hour until the same hour on the next day
 * @param paperWidth receipt paper in millimetres, 80 or 58
 */
public record SettingsResponse(String restaurantName, String address, String phone, String logoPath,
		String billFooter, BigDecimal cashierDiscountLimit, BigDecimal deliveryCharge, int paperWidth,
		int dayStartHour) {
}
