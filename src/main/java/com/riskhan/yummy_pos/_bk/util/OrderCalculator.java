package com.riskhan.yummy_pos._bk.util;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.LineStatus;

/** The only place that works out bill totals. */
public final class OrderCalculator {

	private OrderCalculator() {
	}

	/** Voided lines are not part of the bill. */
	public static void recalculate(Order order) {
		BigDecimal subtotal = BigDecimal.ZERO;
		for (OrderLine line : order.getLines()) {
			line.setLineNet(line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
			if (line.getStatus() != LineStatus.VOIDED) {
				subtotal = subtotal.add(line.getLineNet());
			}
		}
		order.setSubtotal(subtotal);
		order.setTotal(subtotal.add(order.getDeliveryCharge()));
	}

}
