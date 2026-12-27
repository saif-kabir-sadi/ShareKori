package com.sharekori.service.impl;

import com.sharekori.dto.PageResponse;
import com.sharekori.dto.PointTransactionDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.PointTransaction;
import com.sharekori.model.PointTransactionType;
import com.sharekori.model.User;
import com.sharekori.repository.PointTransactionRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.PointService;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PointServiceImpl implements PointService {

	private final PointTransactionRepository pointTransactionRepository;
	private final UserRepository userRepository;
	private final EntityManager entityManager;

	public PointServiceImpl(
			PointTransactionRepository pointTransactionRepository,
			UserRepository userRepository,
			EntityManager entityManager
	) {
		this.pointTransactionRepository = pointTransactionRepository;
		this.userRepository = userRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional
	public void recordTransaction(User user, int amount, PointTransactionType type, Long referenceId, String description) {
		if (amount == Integer.MIN_VALUE) {
			throw AppException.badRequest("Insufficient points balance");
		}
		int minimum = Math.max(0, -amount);
		int maximum = Integer.MAX_VALUE - Math.max(0, amount);
		int updated = userRepository.adjustPoints(user.getId(), amount, minimum, maximum);
		entityManager.refresh(user);
		if (updated == 0) {
			throw AppException.badRequest(amount < 0
					? "Insufficient points. Need " + minimum + " points but you have " + user.getPoints()
					: "Points balance limit exceeded");
		}

		PointTransaction tx = new PointTransaction(user, amount, type, referenceId, description);
		pointTransactionRepository.save(tx);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<PointTransactionDto> getMyHistory(Pageable pageable) {
		String username = SecurityUtils.currentUsername();
		User user = userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));

		Page<PointTransactionDto> page = pointTransactionRepository
				.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable)
				.map(PointTransactionDto::from);

		return PageResponse.from(page);
	}
}
