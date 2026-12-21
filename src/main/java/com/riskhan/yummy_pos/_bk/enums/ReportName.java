package com.riskhan.yummy_pos._bk.enums;

import java.util.Optional;
import java.util.stream.Stream;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Reports of spec section 3.8. The path is used in the address of the API. */
@Getter
@RequiredArgsConstructor
public enum ReportName {

	SALES("sales", "Sales summary"),
	ITEMS("items", "Sales by item"),
	CATEGORIES("categories", "Sales by category"),
	ORDER_TYPES("order-types", "Sales by order type"),
	PAYMENTS("payments", "Payments"),
	PROFIT("profit", "Profit"),
	DISCOUNTS("discounts", "Discounts"),
	REMOVALS("removals", "Cancelled, voided and refunded"),
	STOCK("stock", "Current stock"),
	STOCK_MOVEMENTS("stock-movements", "Stock movements"),
	PURCHASES("purchases", "Purchases");

	private final String path;
	private final String title;

	public static Optional<ReportName> fromPath(String path) {
		return Stream.of(values()).filter(name -> name.path.equals(path)).findFirst();
	}

}
