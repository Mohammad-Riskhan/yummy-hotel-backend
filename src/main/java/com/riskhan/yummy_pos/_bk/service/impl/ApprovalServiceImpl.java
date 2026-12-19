package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.ApproverRequest;
import com.riskhan.yummy_pos._bk.entity.Approval;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.ApprovalType;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.exception.ApprovalInvalidException;
import com.riskhan.yummy_pos._bk.exception.ApprovalRequiredException;
import com.riskhan.yummy_pos._bk.exception.UnauthorizedException;
import com.riskhan.yummy_pos._bk.repository.ApprovalRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.ApprovalService;
import com.riskhan.yummy_pos._bk.service.LoginAttemptService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

	private final LoginAttemptService loginAttemptService;
	private final ApprovalRepository approvalRepository;
	private final UserRepository userRepository;

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void require(ApprovalType type, Order order, OrderLine line, BigDecimal percent, AuthUser user,
			ApproverRequest approver, String reason) {
		Long approverId = user.id();
		if (user.role() == Role.CASHIER) {
			if (approver == null) {
				throw new ApprovalRequiredException(reason);
			}
			approverId = verify(approver);
		}
		Approval approval = new Approval();
		approval.setType(type);
		approval.setOrder(order);
		approval.setOrderLine(line);
		approval.setApprovedPercent(percent);
		approval.setRequestedBy(userRepository.getReferenceById(user.id()));
		approval.setApprovedBy(userRepository.getReferenceById(approverId));
		approval.setCreatedAt(Instant.now());
		approvalRepository.save(approval);
	}

	private Long verify(ApproverRequest request) {
		User approver;
		try {
			approver = loginAttemptService.verify(request.username(), request.password());
		}
		catch (UnauthorizedException ex) {
			throw new ApprovalInvalidException(ex.getMessage());
		}
		if (approver.getRole() == Role.CASHIER) {
			throw new ApprovalInvalidException("Only a manager or admin can approve this.");
		}
		if (approver.isMustChangePassword()) {
			throw new ApprovalInvalidException("This user must log in and choose a new password first.");
		}
		return approver.getId();
	}

}
