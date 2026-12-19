package com.riskhan.yummy_pos._bk.entity;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.riskhan.yummy_pos._bk.enums.LineStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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

@Entity
@Table(name = "order_line")
@Getter
@Setter
public class OrderLine {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "menu_item_id", nullable = false)
	private MenuItem menuItem;

	/** Name and price are copied when the line is added. */
	@Column(nullable = false, length = 100)
	private String itemName;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal unitPrice;

	@Column(nullable = false)
	private int quantity;

	/** Null when there is no discount on this line. */
	@Embedded
	private Discount discount;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal lineNet = BigDecimal.ZERO;

	/** Ingredient cost, fixed when the line is sent to the kitchen. */
	@Column(precision = 12, scale = 2)
	private BigDecimal lineCost;

	private String note;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private LineStatus status = LineStatus.NEW;

	private Instant sentAt;

	private String voidReason;

	/** For voided lines: true when the food was already made, so it became wastage. */
	private Boolean prepared;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "voided_by")
	private User voidedBy;

	private Instant voidedAt;

}
