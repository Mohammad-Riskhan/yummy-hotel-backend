package com.riskhan.yummy_pos._bk.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.IngredientRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.IngredientMapper;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.service.IngredientService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {

	private static final String NAME_USED = "This ingredient already exists.";

	private final IngredientRepository ingredientRepository;
	private final RecipeLineRepository recipeLineRepository;
	private final IngredientMapper ingredientMapper;

	@Override
	@Transactional(readOnly = true)
	public List<IngredientResponse> findAll() {
		return ingredientRepository.findAllByOrderByNameAsc().stream().map(ingredientMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public IngredientResponse create(IngredientRequest request) {
		if (ingredientRepository.existsByName(request.name().trim())) {
			throw new ConflictException("name", NAME_USED);
		}
		Ingredient ingredient = new Ingredient();
		apply(request, ingredient);
		return ingredientMapper.toResponse(ingredientRepository.save(ingredient));
	}

	@Override
	@Transactional
	public IngredientResponse update(Long id, IngredientRequest request) {
		Ingredient ingredient = ingredientRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new NotFoundException("Ingredient not found."));
		if (ingredientRepository.existsByNameAndIdNot(request.name().trim(), id)) {
			throw new ConflictException("name", NAME_USED);
		}
		checkChanges(ingredient, request);
		apply(request, ingredient);
		return ingredientMapper.toResponse(ingredient);
	}

	private void checkChanges(Ingredient ingredient, IngredientRequest request) {
		boolean hasStock = ingredient.getQuantity().signum() != 0;
		if (request.unit() != ingredient.getUnit()
				&& (hasStock || recipeLineRepository.existsByIngredientId(ingredient.getId()))) {
			// 200 g must not silently become 200 pieces.
			throw new ConflictException("unit", "The unit cannot change after the ingredient is used.");
		}
		boolean hasCost = ingredient.getAverageCost().signum() > 0;
		if (hasStock && hasCost && request.averageCost().compareTo(ingredient.getAverageCost()) != 0) {
			throw new ConflictException("averageCost", "The cost of ingredients in stock comes from purchases.");
		}
		if (ingredient.isActive() && !request.active()) {
			List<String> items = recipeLineRepository.findActiveItemNamesUsing(ingredient.getId());
			if (!items.isEmpty()) {
				throw new ConflictException("active", "Used by active menu items: " + String.join(", ", items) + ".");
			}
		}
	}

	private void apply(IngredientRequest request, Ingredient ingredient) {
		ingredient.setName(request.name().trim());
		ingredient.setUnit(request.unit());
		ingredient.setReorderLevel(request.reorderLevel());
		ingredient.setAverageCost(request.averageCost());
		ingredient.setActive(request.active());
	}

}
