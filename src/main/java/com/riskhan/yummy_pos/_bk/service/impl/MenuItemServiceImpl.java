package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.riskhan.yummy_pos._bk.dto.request.CreateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemCostResponse;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemResponse;
import com.riskhan.yummy_pos._bk.entity.Category;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.MenuItemMapper;
import com.riskhan.yummy_pos._bk.repository.CategoryRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.service.ImageService;
import com.riskhan.yummy_pos._bk.service.MenuItemService;
import com.riskhan.yummy_pos._bk.util.RecipeCost;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MenuItemServiceImpl implements MenuItemService {

	private final MenuItemRepository menuItemRepository;
	private final CategoryRepository categoryRepository;
	private final RecipeLineRepository recipeLineRepository;
	private final ImageService imageService;
	private final MenuItemMapper menuItemMapper;

	@Override
	@Transactional(readOnly = true)
	public List<MenuItemResponse> findSellable() {
		return menuItemRepository.findSellable().stream().map(menuItemMapper::toResponse).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MenuItemCostResponse> findAllWithCost() {
		Map<Long, List<RecipeLine>> recipes = recipeLineRepository.findAllWithIngredient().stream()
				.collect(Collectors.groupingBy(line -> line.getMenuItem().getId()));
		return menuItemRepository.findAllWithCategory().stream()
				.map(item -> toCostResponse(item, recipes.getOrDefault(item.getId(), List.of())))
				.toList();
	}

	@Override
	@Transactional
	public MenuItemCostResponse create(CreateMenuItemRequest request) {
		MenuItem item = new MenuItem();
		applyDetails(item, request.categoryId(), request.name(), request.price());
		return toCostResponse(menuItemRepository.save(item), List.of());
	}

	@Override
	@Transactional
	public MenuItemCostResponse update(Long id, UpdateMenuItemRequest request) {
		MenuItem item = findForUpdate(id);
		List<RecipeLine> recipe = recipeLineRepository.findByMenuItemWithIngredient(id);
		if (request.active() && !item.isActive()) {
			checkCanActivate(recipe);
		}
		applyDetails(item, request.categoryId(), request.name(), request.price());
		item.setActive(request.active());
		return toCostResponse(item, recipe);
	}

	@Override
	@Transactional
	public MenuItemCostResponse setImage(Long id, byte[] image) {
		MenuItem item = findForUpdate(id);
		replaceImage(item, imageService.save(image));
		return toCostResponse(item, recipeLineRepository.findByMenuItemWithIngredient(id));
	}

	@Override
	@Transactional
	public MenuItemCostResponse removeImage(Long id) {
		MenuItem item = findForUpdate(id);
		replaceImage(item, null);
		return toCostResponse(item, recipeLineRepository.findByMenuItemWithIngredient(id));
	}

	private void checkCanActivate(List<RecipeLine> recipe) {
		if (recipe.isEmpty()) {
			throw new ConflictException(ErrorCode.RECIPE_REQUIRED, "Add a recipe before activating this item.");
		}
		List<String> inactive = recipe.stream().map(RecipeLine::getIngredient)
				.filter(ingredient -> !ingredient.isActive()).map(Ingredient::getName).toList();
		if (!inactive.isEmpty()) {
			throw new ConflictException(ErrorCode.CONFLICT,
					"The recipe uses inactive ingredients: " + String.join(", ", inactive) + ".");
		}
	}

	private void applyDetails(MenuItem item, Long categoryId, String name, BigDecimal price) {
		Category category = categoryRepository.findById(categoryId)
				.orElseThrow(() -> new InvalidInputException("categoryId", "This category does not exist."));
		item.setCategory(category);
		item.setName(name.trim());
		item.setPrice(price);
	}

	/** Deletes the file that is no longer used: the old one after a commit, the new one after a rollback. */
	private void replaceImage(MenuItem item, String newImage) {
		String oldImage = item.getImagePath();
		item.setImagePath(newImage);
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				String unused = status == STATUS_COMMITTED ? oldImage : newImage;
				if (unused != null) {
					imageService.delete(unused);
				}
			}
		});
	}

	private MenuItem findForUpdate(Long id) {
		return menuItemRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new NotFoundException("Menu item not found."));
	}

	private MenuItemCostResponse toCostResponse(MenuItem item, List<RecipeLine> recipe) {
		return menuItemMapper.toCostResponse(item, RecipeCost.of(item.getPrice(), recipe));
	}

}
