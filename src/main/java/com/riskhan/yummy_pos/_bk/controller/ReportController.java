package com.riskhan.yummy_pos._bk.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.response.DashboardResponse;
import com.riskhan.yummy_pos._bk.dto.response.ReportResponse;
import com.riskhan.yummy_pos._bk.service.ReportService;
import com.riskhan.yummy_pos._bk.util.ReportCsv;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class ReportController {

	private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

	private final ReportService reportService;

	@GetMapping("/dashboard")
	public DashboardResponse findToday() {
		return reportService.findToday();
	}

	@GetMapping("/{name}")
	public ReportResponse find(@PathVariable String name, @RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(defaultValue = "false") boolean byMonth) {
		return reportService.find(name, from, to, byMonth);
	}

	@GetMapping(path = "/{name}", params = "format=csv")
	public ResponseEntity<byte[]> export(@PathVariable String name, @RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(defaultValue = "false") boolean byMonth) {
		ReportResponse report = reportService.find(name, from, to, byMonth);
		return ResponseEntity.ok().contentType(CSV)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
						.filename(name + "-" + report.from() + "-" + report.to() + ".csv").build().toString())
				.body(ReportCsv.write(report));
	}

}
