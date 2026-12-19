package com.riskhan.yummy_pos._bk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.riskhan.yummy_pos._bk.entity.RecipeLine;

/** Cost, expected profit and margin of one portion. The amounts are null without a recipe. */
public record RecipeCost(int ingredientCount, boolean complete, BigDecimal total, BigDecimal profit,
		BigDecimal marginPercent) {

	private static final RecipeCost NO_RECIPE = new RecipeCost(0, false, null, null, null);

	/** The lines must have their ingredient loaded. The price must be above 0. */
	public static RecipeCost of(BigDecimal price, List<RecipeLine> lines) {
		if (lines.isEmpty()) {
			return NO_RECIPE;
		}
		// Round only the sum: the cost of a few grams can be less than one cent.
		BigDecimal total = lines.stream()
				.map(line -> line.getQuantity().multiply(line.getIngredient().getAverageCost()))
				.reduce(BigDecimal.ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		boolean complete = lines.stream().allMatch(line -> line.getIngredient().getAverageCost().signum() > 0);
		BigDecimal profit = price.subtract(total);
		BigDecimal margin = profit.multiply(BigDecimal.valueOf(100)).divide(price, 2, RoundingMode.HALF_UP);
		return new RecipeCost(lines.size(), complete, total, profit, margin);
	}

}
