package com.riskhan.yummy_pos._bk.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.riskhan.yummy_pos._bk.enums.Unit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

/** Quantities and cost are per base unit: 1 g, 1 ml or 1 piece. */
@Entity
@Table(name = "ingredient")
@Getter
@Setter
public class Ingredient {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String name;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private Unit unit;

	/** Only StockService may change this. */
	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal quantity = BigDecimal.ZERO;

	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal reorderLevel = BigDecimal.ZERO;

	@Column(nullable = false, precision = 14, scale = 6)
	private BigDecimal averageCost = BigDecimal.ZERO;

	@Column(nullable = false)
	private boolean active = true;

}
