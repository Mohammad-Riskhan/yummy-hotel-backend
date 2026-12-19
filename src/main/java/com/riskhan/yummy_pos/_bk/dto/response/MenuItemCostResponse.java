package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

/**
 * For managers and admins. Cost, profit and margin are null without a recipe.
 * costComplete is false when an ingredient has no cost yet, so the profit looks too high.
 */
public record MenuItemCostResponse(Long id, Long categoryId, String categoryName, String name, BigDecimal price,
		String imagePath, boolean active, int ingredientCount, boolean costComplete, BigDecimal recipeCost,
		BigDecimal profit, BigDecimal marginPercent) {
}
