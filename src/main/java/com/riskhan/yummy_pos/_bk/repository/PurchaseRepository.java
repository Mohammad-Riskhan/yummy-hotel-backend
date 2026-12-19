package com.riskhan.yummy_pos._bk.repository;

import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.Purchase;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

	@Query("""
			select p from Purchase p join fetch p.supplier join fetch p.createdBy
			order by p.purchaseDate desc, p.id desc
			""")
	Slice<Purchase> findNewestFirst(Pageable pageable);

	@Query("""
			select p from Purchase p join fetch p.supplier join fetch p.createdBy
			join fetch p.lines l join fetch l.ingredient
			where p.id = :id
			""")
	Optional<Purchase> findWithLines(Long id);

}
