package com.riskhan.yummy_pos._bk.service.impl;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.RecipeRequest;
import com.riskhan.yummy_pos._bk.dto.response.RecipeLineResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.MenuItemMapper;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.MenuItemRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.service.RecipeService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RecipeServiceImpl implements RecipeService {

	private final MenuItemRepository menuItemRepository;
	private final RecipeLineRepository recipeLineRepository;
	private final IngredientRepository ingredientRepository;
	private final MenuItemMapper menuItemMapper;

	@Override
	@Transactional(readOnly = true)
	public List<RecipeLineResponse> find(Long menuItemId) {
		if (!menuItemRepository.existsById(menuItemId)) {
			throw itemNotFound();
		}
		return recipeLineRepository.findByMenuItemWithIngredient(menuItemId).stream()
				.map(menuItemMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public List<RecipeLineResponse> replace(Long menuItemId, RecipeRequest request) {
		MenuItem item = menuItemRepository.findByIdForUpdate(menuItemId).orElseThrow(this::itemNotFound);
		if (item.isActive() && request.lines().isEmpty()) {
			throw new ConflictException(ErrorCode.RECIPE_REQUIRED,
					"An active item needs a recipe. Deactivate it before removing the last ingredient.");
		}

		// Lines that stay are updated in place, because (item, ingredient) is unique.
		Map<Long, RecipeLine> oldLines = new HashMap<>();
		recipeLineRepository.findByMenuItemWithIngredient(menuItemId)
				.forEach(line -> oldLines.put(line.getIngredient().getId(), line));
		List<RecipeLine> newLines = buildLines(item, request.lines(), oldLines);

		recipeLineRepository.saveAll(newLines);
		recipeLineRepository.deleteAll(oldLines.values());
		return newLines.stream().map(menuItemMapper::toResponse).toList();
	}

	/** Takes each line that is kept out of oldLines, so only removed lines remain there. */
	private List<RecipeLine> buildLines(MenuItem item, List<RecipeRequest.Line> requested,
			Map<Long, RecipeLine> oldLines) {
		Map<Long, Ingredient> ingredients = ingredientRepository
				.findAllById(requested.stream().map(RecipeRequest.Line::ingredientId).toList()).stream()
				.collect(Collectors.toMap(Ingredient::getId, Function.identity()));
		Map<Long, RecipeLine> lines = new LinkedHashMap<>();
		for (int i = 0; i < requested.size(); i++) {
			RecipeRequest.Line line = requested.get(i);
			String field = "lines[" + i + "].ingredientId";
			Ingredient ingredient = ingredients.get(line.ingredientId());
			if (ingredient == null) {
				throw new InvalidInputException(field, "This ingredient does not exist.");
			}
			if (!ingredient.isActive()) {
				throw new InvalidInputException(field, ingredient.getName() + " is inactive.");
			}
			if (lines.containsKey(ingredient.getId())) {
				throw new InvalidInputException(field, ingredient.getName() + " is already in this recipe.");
			}
			RecipeLine entity = oldLines.remove(ingredient.getId());
			if (entity == null) {
				entity = new RecipeLine();
				entity.setMenuItem(item);
				entity.setIngredient(ingredient);
			}
			entity.setQuantity(line.quantity());
			lines.put(ingredient.getId(), entity);
		}
		return List.copyOf(lines.values());
	}

	private NotFoundException itemNotFound() {
		return new NotFoundException("Menu item not found.");
	}

}
