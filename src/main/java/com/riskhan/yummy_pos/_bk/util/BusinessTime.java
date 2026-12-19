package com.riskhan.yummy_pos._bk.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** The restaurant's own calendar day, whatever the time zone of the PC or database. */
public final class BusinessTime {

	public static final ZoneId ZONE = ZoneId.of("Asia/Colombo");

	private BusinessTime() {
	}

	public static LocalDate today() {
		return LocalDate.now(ZONE);
	}

	/** Midnight at the start of this day. */
	public static Instant startOf(LocalDate date) {
		return date.atStartOfDay(ZONE).toInstant();
	}

}
