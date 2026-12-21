package com.riskhan.yummy_pos._bk.dto.response;

import java.math.BigDecimal;

/** For cashiers, so it has no cost or profit. */
public record MenuItemResponse(Long id, Long categoryId, String categoryName, String name, BigDecimal price,
		String imagePath, boolean active) {
}
