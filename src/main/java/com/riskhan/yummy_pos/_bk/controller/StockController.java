package com.riskhan.yummy_pos._bk.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.request.StockAdjustmentRequest;
import com.riskhan.yummy_pos._bk.dto.request.WastageRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.dto.response.LowStockResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockMovementResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.StockService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/stock")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class StockController {

	private final StockService stockService;

	@GetMapping("/low")
	@PreAuthorize("hasRole('CASHIER')")
	public List<LowStockResponse> findLowOrOut() {
		return stockService.findLowOrOut();
	}

	@GetMapping("/movements")
	public PageResponse<StockMovementResponse> findMovements(@RequestParam(required = false) Long ingredientId,
			@RequestParam(defaultValue = "0") int page) {
		return stockService.findMovements(ingredientId, page);
	}

	@PostMapping("/wastage")
	public IngredientResponse recordWastage(@Valid @RequestBody WastageRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return stockService.recordWastage(request, user.id());
	}

	@PostMapping("/adjustments")
	public IngredientResponse adjust(@Valid @RequestBody StockAdjustmentRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return stockService.adjust(request, user.id());
	}

}
