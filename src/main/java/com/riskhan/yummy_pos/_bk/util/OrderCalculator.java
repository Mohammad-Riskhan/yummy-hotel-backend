package com.riskhan.yummy_pos._bk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.riskhan.yummy_pos._bk.entity.Discount;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.DiscountType;
import com.riskhan.yummy_pos._bk.enums.LineStatus;

/** The only place that works out discounts and bill totals. */
public final class OrderCalculator {

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private OrderCalculator() {
	}

	/** Line discounts come first. The bill discount is on what remains, without the delivery charge. */
	public static void recalculate(Order order) {
		BigDecimal subtotal = BigDecimal.ZERO;
		for (OrderLine line : order.getLines()) {
			line.setLineNet(gross(line).subtract(applyDiscount(line.getDiscount(), gross(line))));
			if (line.getStatus() != LineStatus.VOIDED) {
				subtotal = subtotal.add(line.getLineNet());
			}
		}
		order.setSubtotal(subtotal);
		order.setTotal(subtotal.subtract(applyDiscount(order.getDiscount(), subtotal)).add(order.getDeliveryCharge()));
	}

	public static BigDecimal gross(OrderLine line) {
		return line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity()));
	}

	/** All discounts together as a percentage of the full price, to 2 decimals. Use after recalculate. */
	public static BigDecimal totalDiscountPercent(Order order) {
		BigDecimal gross = BigDecimal.ZERO;
		for (OrderLine line : order.getLines()) {
			if (line.getStatus() != LineStatus.VOIDED) {
				gross = gross.add(gross(line));
			}
		}
		if (gross.signum() == 0) {
			return BigDecimal.ZERO;
		}
		BigDecimal afterDiscounts = order.getTotal().subtract(order.getDeliveryCharge());
		return gross.subtract(afterDiscounts).multiply(HUNDRED).divide(gross, 2, RoundingMode.HALF_UP);
	}

	/** A fixed amount never takes off more than there is, for example after items were removed. */
	private static BigDecimal applyDiscount(Discount discount, BigDecimal price) {
		if (discount == null) {
			return BigDecimal.ZERO;
		}
		discount.setAmount(discount.getType() == DiscountType.PERCENT
				? price.multiply(discount.getValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
				: discount.getValue().min(price));
		return discount.getAmount();
	}

}
