package com.riskhan.yummy_pos._bk.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.riskhan.yummy_pos._bk.dto.response.ReportResponse;
import com.riskhan.yummy_pos._bk.enums.ReportColumnType;

/** Writes a report as a CSV file that opens correctly in Excel. */
public final class ReportCsv {

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
			.withZone(BusinessTime.ZONE);
	private static final Set<ReportColumnType> PER_UNIT = Set.of(ReportColumnType.QUANTITY, ReportColumnType.UNIT_COST);
	/** Without this mark, Excel does not read the file as UTF-8. */
	private static final String UTF8_MARK = "\uFEFF";

	private ReportCsv() {
	}

	public static byte[] write(ReportResponse report) {
		List<ReportResponse.Column> columns = new ArrayList<>(report.columns());
		if (columns.stream().anyMatch(column -> PER_UNIT.contains(column.type()))) {
			// On screen the unit is beside the number. Here numbers stay plain, for calculations.
			columns.add(new ReportResponse.Column("unit", "Unit", ReportColumnType.TEXT));
		}
		StringBuilder csv = new StringBuilder(UTF8_MARK);
		append(csv, columns.stream().map(column -> quote(column.label())));
		for (Map<String, Object> row : report.rows()) {
			append(csv, columns.stream().map(column -> format(column, row.get(column.key()))));
		}
		if (!report.totals().isEmpty() && !report.rows().isEmpty()) {
			append(csv, columns.stream().map(column -> column == columns.get(0) ? "Total"
					: format(column, report.totals().get(column.key()))));
		}
		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	private static void append(StringBuilder csv, Stream<String> cells) {
		csv.append(cells.collect(Collectors.joining(","))).append("\r\n");
	}

	private static String format(ReportResponse.Column column, Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof Instant time) {
			return TIME.format(time);
		}
		if (value instanceof BigDecimal number) {
			return number.toPlainString();
		}
		return column.type() == ReportColumnType.TEXT ? quote(value.toString()) : value.toString();
	}

	/** Text that starts like a formula gets an apostrophe, so Excel does not run what a user typed. */
	private static String quote(String text) {
		String safe = !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0 ? "'" + text : text;
		return "\"" + safe.replace("\"", "\"\"") + "\"";
	}

}
