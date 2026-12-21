package com.riskhan.yummy_pos._bk.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Long> {

	/** Every change to an order locks its row first. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Orders o where o.id = :id")
	Optional<Order> findByIdForUpdate(Long id);

	@Query("select count(o) > 0 from Orders o where o.table.id = :tableId and o.status = OPEN")
	boolean existsOpenOnTable(Long tableId);

	@Query("select o from Orders o where o.table is not null and o.status = OPEN")
	List<Order> findOpenOnTables();

	@Query("""
			select o from Orders o left join fetch o.table join fetch o.createdBy
			where (:status is null or o.status = :status)
			and (:type is null or o.type = :type)
			and (:from is null or o.createdAt >= :from)
			and (:until is null or o.createdAt < :until)
			and (:search is null or o.orderNo like concat('%', :search, '%')
				or o.customerName like concat('%', :search, '%')
				or o.customerPhone like concat('%', :search, '%'))
			order by o.id desc
			""")
	Slice<Order> search(OrderStatus status, OrderType type, Instant from, Instant until, String search,
			Pageable pageable);

}
