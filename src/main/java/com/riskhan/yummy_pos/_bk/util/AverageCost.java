package com.riskhan.yummy_pos._bk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cost per base unit, with 6 decimal places because one gram costs very little. */
public final class AverageCost {

	private static final int SCALE = 6;

	private AverageCost() {
	}

	/** The average after a purchase. Without stock, it is the cost of the new purchase alone. */
	public static BigDecimal afterPurchase(BigDecimal currentQuantity, BigDecimal currentAverage,
			BigDecimal boughtQuantity, BigDecimal purchaseCost) {
		if (currentQuantity.signum() <= 0) {
			return perUnit(purchaseCost, boughtQuantity);
		}
		BigDecimal value = currentQuantity.multiply(currentAverage).add(purchaseCost);
		return perUnit(value, currentQuantity.add(boughtQuantity));
	}

	public static BigDecimal perUnit(BigDecimal totalCost, BigDecimal quantity) {
		return totalCost.divide(quantity, SCALE, RoundingMode.HALF_UP);
	}

}
