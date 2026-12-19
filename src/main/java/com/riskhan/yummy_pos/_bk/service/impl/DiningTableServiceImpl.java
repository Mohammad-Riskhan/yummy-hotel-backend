package com.riskhan.yummy_pos._bk.service.impl;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.DiningTableRequest;
import com.riskhan.yummy_pos._bk.dto.response.DiningTableResponse;
import com.riskhan.yummy_pos._bk.entity.DiningTable;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.DiningTableMapper;
import com.riskhan.yummy_pos._bk.repository.DiningTableRepository;
import com.riskhan.yummy_pos._bk.repository.OrderRepository;
import com.riskhan.yummy_pos._bk.service.DiningTableService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiningTableServiceImpl implements DiningTableService {

	private static final String NAME_USED = "This table already exists.";

	private final DiningTableRepository tableRepository;
	private final OrderRepository orderRepository;
	private final DiningTableMapper tableMapper;

	@Override
	@Transactional(readOnly = true)
	public List<DiningTableResponse> findAll() {
		Map<Long, Order> openOrders = orderRepository.findOpenOnTables().stream()
				.collect(Collectors.toMap(order -> order.getTable().getId(), Function.identity()));
		return tableRepository.findAllInOrder().stream()
				.map(table -> tableMapper.toResponse(table, openOrders.get(table.getId()))).toList();
	}

	@Override
	@Transactional
	public DiningTableResponse create(DiningTableRequest request) {
		if (tableRepository.existsByName(request.name().trim())) {
			throw new ConflictException("name", NAME_USED);
		}
		DiningTable table = new DiningTable();
		apply(request, table);
		return tableMapper.toResponse(tableRepository.save(table), null);
	}

	@Override
	@Transactional
	public DiningTableResponse update(Long id, DiningTableRequest request) {
		DiningTable table = tableRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new NotFoundException("Table not found."));
		if (tableRepository.existsByNameAndIdNot(request.name().trim(), id)) {
			throw new ConflictException("name", NAME_USED);
		}
		if (!request.active() && orderRepository.existsOpenOnTable(id)) {
			throw new ConflictException("active", "This table has an open order.");
		}
		apply(request, table);
		return tableMapper.toResponse(table, null);
	}

	private void apply(DiningTableRequest request, DiningTable table) {
		table.setName(request.name().trim());
		table.setSeats(request.seats());
		table.setActive(request.active());
	}

}
