package com.riskhan.yummy_pos._bk.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.riskhan.yummy_pos._bk.dto.request.CreateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.request.RecipeRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemCostResponse;
import com.riskhan.yummy_pos._bk.dto.response.RecipeLineResponse;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.MenuItemService;
import com.riskhan.yummy_pos._bk.service.RecipeService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/menu-items")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class MenuItemController {

	private final MenuItemService menuItemService;
	private final RecipeService recipeService;

	/** Cashiers get only items they can sell, without cost. */
	@GetMapping
	@PreAuthorize("hasRole('CASHIER')")
	public List<?> findAll(@AuthenticationPrincipal AuthUser user) {
		return user.role() == Role.CASHIER ? menuItemService.findSellable() : menuItemService.findAllWithCost();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public MenuItemCostResponse create(@Valid @RequestBody CreateMenuItemRequest request) {
		return menuItemService.create(request);
	}

	@PutMapping("/{id}")
	public MenuItemCostResponse update(@PathVariable Long id, @Valid @RequestBody UpdateMenuItemRequest request) {
		return menuItemService.update(id, request);
	}

	@PostMapping("/{id}/image")
	public MenuItemCostResponse setImage(@PathVariable Long id, @RequestParam MultipartFile file)
			throws IOException {
		return menuItemService.setImage(id, file.getBytes());
	}

	@DeleteMapping("/{id}/image")
	public MenuItemCostResponse removeImage(@PathVariable Long id) {
		return menuItemService.removeImage(id);
	}

	@GetMapping("/{id}/recipe")
	public List<RecipeLineResponse> findRecipe(@PathVariable Long id) {
		return recipeService.find(id);
	}

	@PutMapping("/{id}/recipe")
	public List<RecipeLineResponse> replaceRecipe(@PathVariable Long id,
			@Valid @RequestBody RecipeRequest request) {
		return recipeService.replace(id, request);
	}

}
