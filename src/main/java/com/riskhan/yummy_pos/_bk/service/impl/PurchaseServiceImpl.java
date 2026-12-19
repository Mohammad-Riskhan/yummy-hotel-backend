package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.CreatePurchaseRequest;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseSummaryResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.Purchase;
import com.riskhan.yummy_pos._bk.entity.PurchaseLine;
import com.riskhan.yummy_pos._bk.entity.Supplier;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.PurchaseMapper;
import com.riskhan.yummy_pos._bk.repository.IngredientRepository;
import com.riskhan.yummy_pos._bk.repository.PurchaseRepository;
import com.riskhan.yummy_pos._bk.repository.SupplierRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.service.PurchaseService;
import com.riskhan.yummy_pos._bk.service.StockService;
import com.riskhan.yummy_pos._bk.util.BusinessTime;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PurchaseServiceImpl implements PurchaseService {

	private static final int PAGE_SIZE = 25;

	private final PurchaseRepository purchaseRepository;
	private final SupplierRepository supplierRepository;
	private final IngredientRepository ingredientRepository;
	private final UserRepository userRepository;
	private final StockService stockService;
	private final PurchaseMapper purchaseMapper;

	@Override
	@Transactional(readOnly = true)
	public PageResponse<PurchaseSummaryResponse> findAll(int page) {
		return PageResponse.of(purchaseRepository.findNewestFirst(PageRequest.of(Math.max(page, 0), PAGE_SIZE)),
				purchaseMapper::toSummary);
	}

	@Override
	@Transactional(readOnly = true)
	public PurchaseResponse findById(Long id) {
		return purchaseRepository.findWithLines(id).map(purchaseMapper::toResponse)
				.orElseThrow(() -> new NotFoundException("Purchase not found."));
	}

	@Override
	@Transactional
	public PurchaseResponse create(CreatePurchaseRequest request, Long userId) {
		if (request.purchaseDate().isAfter(BusinessTime.today())) {
			throw new InvalidInputException("purchaseDate", "The date cannot be in the future.");
		}
		Purchase purchase = new Purchase();
		purchase.setSupplier(findActiveSupplier(request.supplierId()));
		purchase.setInvoiceNo(TextUtil.trimToNull(request.invoiceNo()));
		purchase.setPurchaseDate(request.purchaseDate());
		purchase.setCreatedBy(userRepository.getReferenceById(userId));
		purchase.setCreatedAt(Instant.now());
		addLines(purchase, request.lines());
		purchase.setTotalCost(purchase.getLines().stream().map(PurchaseLine::getTotalCost)
				.reduce(BigDecimal.ZERO, BigDecimal::add));

		purchaseRepository.save(purchase);
		stockService.receive(purchase);
		return purchaseMapper.toResponse(purchase);
	}

	private void addLines(Purchase purchase, List<CreatePurchaseRequest.Line> requested) {
		Map<Long, Ingredient> ingredients = ingredientRepository
				.findAllByIdForUpdate(requested.stream().map(CreatePurchaseRequest.Line::ingredientId).toList())
				.stream().collect(Collectors.toMap(Ingredient::getId, Function.identity()));
		Set<Long> used = new HashSet<>();
		for (int i = 0; i < requested.size(); i++) {
			CreatePurchaseRequest.Line line = requested.get(i);
			String field = "lines[" + i + "].ingredientId";
			Ingredient ingredient = ingredients.get(line.ingredientId());
			if (ingredient == null) {
				throw new InvalidInputException(field, "This ingredient does not exist.");
			}
			if (!ingredient.isActive()) {
				throw new InvalidInputException(field, ingredient.getName() + " is inactive.");
			}
			if (!used.add(ingredient.getId())) {
				throw new InvalidInputException(field, ingredient.getName() + " is already in this purchase.");
			}
			PurchaseLine entity = new PurchaseLine();
			entity.setPurchase(purchase);
			entity.setIngredient(ingredient);
			entity.setQuantity(line.quantity());
			entity.setTotalCost(line.totalCost());
			purchase.getLines().add(entity);
		}
	}

	private Supplier findActiveSupplier(Long id) {
		Supplier supplier = supplierRepository.findById(id)
				.orElseThrow(() -> new InvalidInputException("supplierId", "This supplier does not exist."));
		if (!supplier.isActive()) {
			throw new InvalidInputException("supplierId", "This supplier is inactive.");
		}
		return supplier;
	}

}
