package com.riskhan.yummy_pos._bk.enums;

import java.math.BigDecimal;

public enum StockStatus {

	OK, LOW, OUT;

	/** Out at zero or less, low at the reorder level or less. */
	public static StockStatus of(BigDecimal quantity, BigDecimal reorderLevel) {
		if (quantity.signum() <= 0) {
			return OUT;
		}
		return quantity.compareTo(reorderLevel) <= 0 ? LOW : OK;
	}

}
