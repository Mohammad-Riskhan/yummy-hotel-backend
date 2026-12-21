package com.riskhan.yummy_pos._bk.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.riskhan.yummy_pos._bk.enums.ReportColumnType;

import jakarta.persistence.Column;

/**
 * Every report has this form, so the screen, the print and the CSV file show the same data.
 *
 * @param rows one map per row, with a value for each column key
 * @param totals values for the columns that have a total; empty when the report has none
 */
public record ReportResponse(String title, LocalDate from, LocalDate to, List<Column> columns,
		List<Map<String, Object>> rows, Map<String, Object> totals) {

	public record Column(String key, String label, ReportColumnType type) {
	}

}
