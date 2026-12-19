package com.riskhan.yummy_pos._bk.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.riskhan.yummy_pos._bk.entity.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, Long id);

	List<Supplier> findAllByOrderByNameAsc();

}
