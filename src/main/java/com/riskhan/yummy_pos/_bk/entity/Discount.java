package com.riskhan.yummy_pos._bk.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.riskhan.yummy_pos._bk.enums.DiscountType;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import lombok.Getter;
import lombok.Setter;

/** A discount on one line or on the whole bill. */
@Embeddable
@Getter
@Setter
public class Discount {

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "discount_type", length = 20)
	private DiscountType type;

	/** The percentage or the amount that the user entered. */
	@Column(name = "discount_value", precision = 12, scale = 2)
	private BigDecimal value;

	/** The money taken off. Set only by OrderCalculator. */
	@Column(name = "discount_amount", precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(name = "discount_reason")
	private String reason;

}
