package com.riskhan.yummy_pos._bk.service;

import java.time.LocalDate;

import com.riskhan.yummy_pos._bk.dto.response.DashboardResponse;
import com.riskhan.yummy_pos._bk.dto.response.ReportResponse;

public interface ReportService {

	/** Without dates, the report is for the current business day. */
	ReportResponse find(String path, LocalDate from, LocalDate to, boolean byMonth);

	DashboardResponse findToday();

}
