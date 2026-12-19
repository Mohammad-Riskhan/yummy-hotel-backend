package com.riskhan.yummy_pos._bk.dto.request;

import java.math.BigDecimal;

/** Details that depend on the order type. Those that the type does not use are ignored. */
public interface OrderDetails {

	Long tableId();

	String customerName();

	String customerPhone();

	String customerAddress();

	BigDecimal deliveryCharge();

}
