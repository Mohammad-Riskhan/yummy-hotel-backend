package com.riskhan.yummy_pos._bk.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.request.DiningTableRequest;
import com.riskhan.yummy_pos._bk.dto.response.DiningTableResponse;
import com.riskhan.yummy_pos._bk.service.DiningTableService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tables")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class DiningTableController {

	private final DiningTableService tableService;

	@GetMapping
	@PreAuthorize("hasRole('CASHIER')")
	public List<DiningTableResponse> findAll() {
		return tableService.findAll();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public DiningTableResponse create(@Valid @RequestBody DiningTableRequest request) {
		return tableService.create(request);
	}

	@PutMapping("/{id}")
	public DiningTableResponse update(@PathVariable Long id, @Valid @RequestBody DiningTableRequest request) {
		return tableService.update(id, request);
	}

}
