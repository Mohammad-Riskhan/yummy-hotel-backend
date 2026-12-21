package com.riskhan.yummy_pos._bk.repository;

import java.time.LocalDate;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/** Gives each order the next number of the day. */
@Repository
@RequiredArgsConstructor
public class OrderNumberRepository {

	private final JdbcTemplate jdbcTemplate;

	/** The row stays locked until the order is saved, so no number is used twice or skipped. */
	@Transactional(propagation = Propagation.MANDATORY)
	public int next(LocalDate date) {
		jdbcTemplate.update("""
				insert into order_number (business_date, last_number) values (?, 1)
				on duplicate key update last_number = last_number + 1
				""", date);
		return jdbcTemplate.queryForObject("select last_number from order_number where business_date = ?",
				Integer.class, date);
	}

}
