package com.riskhan.yummy_pos._bk.entity;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.riskhan.yummy_pos._bk.enums.StockMovementType;
import com.riskhan.yummy_pos._bk.enums.StockReferenceType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

/** History of one stock change. Only StockService creates these. */
@Entity
@Immutable
@Table(name = "stock_movement")
@Getter
@Setter
public class StockMovement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingredient_id", nullable = false)
	private Ingredient ingredient;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private StockMovementType type;

	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal quantityChange;

	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal quantityAfter;

	@Column(nullable = false, precision = 14, scale = 6)
	private BigDecimal unitCost;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(length = 20)
	private StockReferenceType referenceType;

	private Long referenceId;

	private String reason;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(nullable = false)
	private Instant createdAt;

}
