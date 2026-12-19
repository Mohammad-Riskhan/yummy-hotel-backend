package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.StockAdjustmentRequest;
import com.riskhan.yummy_pos._bk.dto.request.WastageRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.dto.response.LowStockResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockMovementResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.Purchase;
import com.riskhan.yummy_pos._bk.entity.PurchaseLine;
import com.riskhan.yummy_pos._bk.entity.StockMovement;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.StockMovementType;
import com.riskhan.yummy_pos._bk.enums.StockReferenceType;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.mapper.IngredientMapper;
import com.riskhan.yummy_pos._bk.mapper.StockMovementMapper;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.StockMovementRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.service.StockService;
import com.riskhan.yummy_pos._bk.util.AverageCost;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

	private static final int PAGE_SIZE = 50;

	private final IngredientRepository ingredientRepository;
	private final StockMovementRepository movementRepository;
	private final UserRepository userRepository;
	private final IngredientMapper ingredientMapper;
	private final StockMovementMapper movementMapper;

	@Override
	@Transactional(readOnly = true)
	public List<LowStockResponse> findLowOrOut() {
		return ingredientRepository.findLowOrOut().stream().map(ingredientMapper::toLowStockResponse).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<StockMovementResponse> findMovements(Long ingredientId, int page) {
		return PageResponse.of(
				movementRepository.findNewestFirst(ingredientId, PageRequest.of(Math.max(page, 0), PAGE_SIZE)),
				movementMapper::toResponse);
	}

	@Override
	@Transactional
	public IngredientResponse recordWastage(WastageRequest request, Long userId) {
		Ingredient ingredient = findForUpdate(request.ingredientId());
		StockMovement movement = move(ingredient, StockMovementType.WASTAGE, request.quantity().negate(),
				ingredient.getAverageCost(), userRepository.getReferenceById(userId));
		movement.setReason(request.reason().trim());
		movementRepository.save(movement);
		return ingredientMapper.toResponse(ingredient);
	}

	@Override
	@Transactional
	public IngredientResponse adjust(StockAdjustmentRequest request, Long userId) {
		Ingredient ingredient = findForUpdate(request.ingredientId());
		BigDecimal change = request.countedQuantity().subtract(ingredient.getQuantity());
		if (change.signum() == 0) {
			throw new InvalidInputException("countedQuantity", "This is already the quantity in stock.");
		}
		StockMovement movement = move(ingredient, StockMovementType.ADJUSTMENT, change,
				ingredient.getAverageCost(), userRepository.getReferenceById(userId));
		movement.setReason(request.reason().trim());
		movementRepository.save(movement);
		return ingredientMapper.toResponse(ingredient);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void receive(Purchase purchase) {
		for (PurchaseLine line : purchase.getLines()) {
			Ingredient ingredient = line.getIngredient();
			ingredient.setAverageCost(AverageCost.afterPurchase(ingredient.getQuantity(),
					ingredient.getAverageCost(), line.getQuantity(), line.getTotalCost()));
			StockMovement movement = move(ingredient, StockMovementType.PURCHASE, line.getQuantity(),
					AverageCost.perUnit(line.getTotalCost(), line.getQuantity()), purchase.getCreatedBy());
			movement.setReferenceType(StockReferenceType.PURCHASE);
			movement.setReferenceId(purchase.getId());
			movementRepository.save(movement);
		}
	}

	/** Changes the quantity and returns the matching movement, which the caller completes and saves. */
	private StockMovement move(Ingredient ingredient, StockMovementType type, BigDecimal change,
			BigDecimal unitCost, User user) {
		ingredient.setQuantity(ingredient.getQuantity().add(change));
		StockMovement movement = new StockMovement();
		movement.setIngredient(ingredient);
		movement.setType(type);
		movement.setQuantityChange(change);
		movement.setQuantityAfter(ingredient.getQuantity());
		movement.setUnitCost(unitCost);
		movement.setUser(user);
		movement.setCreatedAt(Instant.now());
		return movement;
	}

	private Ingredient findForUpdate(Long id) {
		return ingredientRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new InvalidInputException("ingredientId", "This ingredient does not exist."));
	}

}
