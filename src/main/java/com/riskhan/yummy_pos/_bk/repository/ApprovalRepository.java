package com.riskhan.yummy_pos._bk.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.riskhan.yummy_pos._bk.entity.Approval;
import com.riskhan.yummy_pos._bk.enums.ApprovalType;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {

	/** The newest approval of this kind for an order. */
	Optional<Approval> findFirstByOrderIdAndTypeOrderByIdDesc(Long orderId, ApprovalType type);

}
