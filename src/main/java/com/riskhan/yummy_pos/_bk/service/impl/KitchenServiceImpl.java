package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.OrderLineIngredient;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.OrderLineIngredientRepository;
import com.riskhan.yummy_pos._bk.repository.RecipeLineRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.service.KitchenService;
import com.riskhan.yummy_pos._bk.service.StockService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class KitchenServiceImpl implements KitchenService {

	private final OrderLineIngredientRepository usageRepository;
	private final RecipeLineRepository recipeLineRepository;
	private final IngredientRepository ingredientRepository;
	private final UserRepository userRepository;
	private final StockService stockService;

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void sendNewLines(Order order, Long userId) {
		List<OrderLine> newLines = order.getLines(LineStatus.NEW);
		if (newLines.isEmpty()) {
			return;
		}
		// The same time on every line marks them as one kitchen ticket.
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		Map<Long, List<RecipeLine>> recipes = findRecipes(newLines);
		lockIngredients(recipes.values().stream().flatMap(List::stream).map(RecipeLine::getIngredient));

		List<OrderLineIngredient> usages = new ArrayList<>();
		for (OrderLine line : newLines) {
			List<OrderLineIngredient> lineUsages = recipes.getOrDefault(line.getMenuItem().getId(), List.of())
					.stream().map(recipeLine -> newUsage(line, recipeLine)).toList();
			line.setLineCost(lineUsages.stream().map(usage -> usage.getQuantity().multiply(usage.getUnitCost()))
					.reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP));
			line.setStatus(LineStatus.SENT);
			line.setSentAt(now);
			usages.addAll(lineUsages);
		}
		usageRepository.saveAll(usages);
		stockService.sell(order, usages, userRepository.getReferenceById(userId));
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void voidLines(Order order, List<OrderLine> lines, String reason, boolean prepared, Long userId) {
		User voidedBy = userRepository.getReferenceById(userId);
		List<OrderLineIngredient> usages = usageRepository.findByLines(lines);
		lockIngredients(usages.stream().map(OrderLineIngredient::getIngredient));
		stockService.reverseSale(order, usages, voidedBy, prepared, reason);
		for (OrderLine line : lines) {
			line.setStatus(LineStatus.VOIDED);
			line.setVoidReason(reason);
			line.setPrepared(prepared);
			line.setVoidedBy(voidedBy);
			line.setVoidedAt(Instant.now());
		}
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public List<StockShortageResponse> findShortages(Order order) {
		List<OrderLine> newLines = order.getLines(LineStatus.NEW);
		if (order.getStatus() != OrderStatus.OPEN || newLines.isEmpty()) {
			return List.of();
		}
		Map<Long, List<RecipeLine>> recipes = findRecipes(newLines);
		Map<Long, BigDecimal> needed = new HashMap<>();
		for (OrderLine line : newLines) {
			for (RecipeLine recipeLine : recipes.getOrDefault(line.getMenuItem().getId(), List.of())) {
				needed.merge(recipeLine.getIngredient().getId(),
						recipeLine.getQuantity().multiply(BigDecimal.valueOf(line.getQuantity())), BigDecimal::add);
			}
		}
		return stockService.findShortages(needed);
	}

	private OrderLineIngredient newUsage(OrderLine line, RecipeLine recipeLine) {
		OrderLineIngredient usage = new OrderLineIngredient();
		usage.setOrderLine(line);
		usage.setIngredient(recipeLine.getIngredient());
		usage.setQuantity(recipeLine.getQuantity().multiply(BigDecimal.valueOf(line.getQuantity())));
		usage.setUnitCost(recipeLine.getIngredient().getAverageCost());
		return usage;
	}

	/** The recipe lines of each menu item. Their ingredients are not loaded yet. */
	private Map<Long, List<RecipeLine>> findRecipes(List<OrderLine> lines) {
		Set<Long> itemIds = lines.stream().map(line -> line.getMenuItem().getId()).collect(Collectors.toSet());
		return recipeLineRepository.findByMenuItems(itemIds).stream()
				.collect(Collectors.groupingBy(line -> line.getMenuItem().getId()));
	}

	/** Must be the first time these ingredients are read, or Hibernate would keep the older values. */
	private void lockIngredients(Stream<Ingredient> ingredients) {
		ingredientRepository.findAllByIdForUpdate(ingredients.map(Ingredient::getId).collect(Collectors.toSet()));
	}

}
