package com.riskhan.yummy_pos._bk.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** The restaurant's own time, whatever the time zone of the PC or database. */
public final class BusinessTime {

	public static final ZoneId ZONE = ZoneId.of("Asia/Colombo");

	private BusinessTime() {
	}

	/** The calendar date. */
	public static LocalDate today() {
		return LocalDate.now(ZONE);
	}

	/** The business day of a moment. With a day that starts at 4, a sale at 01:00 belongs to the day before. */
	public static LocalDate businessDate(Instant moment, int dayStartHour) {
		return moment.atZone(ZONE).minusHours(dayStartHour).toLocalDate();
	}

	/** The moment when this business day starts. */
	public static Instant startOf(LocalDate date, int dayStartHour) {
		return date.atTime(dayStartHour, 0).atZone(ZONE).toInstant();
	}

}
