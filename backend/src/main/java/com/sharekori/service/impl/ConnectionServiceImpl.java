package com.sharekori.service.impl;

import com.sharekori.dto.ConnectionDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.UserProfileDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.Connection;
import com.sharekori.model.ConnectionStatus;
import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.ConnectionRepository;
import com.sharekori.repository.ResourceAccessRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.ConnectionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class ConnectionServiceImpl implements ConnectionService {

	private final ConnectionRepository connectionRepository;
	private final UserRepository userRepository;
	private final ResourceRepository resourceRepository;
	private final ResourceAccessRepository resourceAccessRepository;

	public ConnectionServiceImpl(
			ConnectionRepository connectionRepository,
			UserRepository userRepository,
			ResourceRepository resourceRepository,
			ResourceAccessRepository resourceAccessRepository
	) {
		this.connectionRepository = connectionRepository;
		this.userRepository = userRepository;
		this.resourceRepository = resourceRepository;
		this.resourceAccessRepository = resourceAccessRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserProfileDto> discoverUsers(String query, Pageable pageable) {
		User currentUser = getAuthenticatedUser();
		String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;

		Page<UserProfileDto> page = userRepository
				.discoverUsers(currentUser.getId(), AccountStatus.BANNED, cleanQuery, pageable)
				.map(u -> mapUserProfile(currentUser, u));

		return PageResponse.from(page);
	}

	@Override
	@Transactional(readOnly = true)
	public UserProfileDto getUserProfile(Long userId) {
		User currentUser = getAuthenticatedUser();
		User target = userRepository.findById(userId)
				.orElseThrow(() -> AppException.notFound("User not found"));
		if (target.getStatus() == AccountStatus.BANNED && currentUser.getRole() != Role.ADMIN) {
			throw AppException.notFound("User not found");
		}
		return mapUserProfile(currentUser, target);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<ResourceDto> getUserResources(Long userId, Pageable pageable) {
		User currentUser = getAuthenticatedUser();
		if (!userRepository.existsById(userId)) {
			throw AppException.notFound("User not found");
		}

		Page<Resource> page = resourceRepository.findByUploaderIdAndStatusOrderByCreatedAtDescIdDesc(
				userId, ResourceStatus.ACTIVE, pageable
		);
		List<Long> ids = page.getContent().stream().map(Resource::getId).toList();
		Set<Long> unlockedIds = ids.isEmpty()
				? Collections.emptySet()
				: resourceAccessRepository.findUnlockedResourceIds(currentUser.getId(), ids);

		return PageResponse.from(page.map(r -> ResourceDto.from(
				r,
				r.getUploader().getId().equals(currentUser.getId())
						|| currentUser.getRole() == Role.ADMIN
						|| r.getPointCost() == 0
						|| unlockedIds.contains(r.getId())
		)));
	}

	@Override
	@Transactional
	public ConnectionDto sendRequest(Long targetUserId) {
		User currentUser = getAuthenticatedUser();
		if (currentUser.getId().equals(targetUserId)) {
			throw AppException.badRequest("You cannot connect with yourself");
		}

		User targetUser = userRepository.findById(targetUserId)
				.orElseThrow(() -> AppException.notFound("Target user not found"));
		if (targetUser.getStatus() == AccountStatus.BANNED) {
			throw AppException.badRequest("Cannot connect with this user");
		}

		Optional<Connection> existingOpt = connectionRepository.findBetweenUsers(currentUser.getId(), targetUserId);
		if (existingOpt.isPresent()) {
			Connection existing = existingOpt.get();
			if (existing.getStatus() == ConnectionStatus.ACCEPTED) {
				throw AppException.conflict("You are already connected with this user");
			}
			if (existing.getStatus() == ConnectionStatus.PENDING) {
				throw AppException.conflict("A connection request is already pending between you");
			}
			// Re-send if previously rejected
			existing.setRequester(currentUser);
			existing.setAddressee(targetUser);
			existing.setStatus(ConnectionStatus.PENDING);
			return ConnectionDto.from(connectionRepository.save(existing));
		}

		Connection created = connectionRepository.save(
				new Connection(currentUser, targetUser, ConnectionStatus.PENDING)
		);
		return ConnectionDto.from(created);
	}

	@Override
	@Transactional
	public ConnectionDto acceptRequest(Long connectionId) {
		User currentUser = getAuthenticatedUser();
		Connection connection = connectionRepository.findWithUsersById(connectionId)
				.orElseThrow(() -> AppException.notFound("Connection request not found"));

		if (!connection.getAddressee().getId().equals(currentUser.getId())) {
			throw AppException.forbidden("Only the recipient can accept a connection request");
		}
		if (connection.getStatus() != ConnectionStatus.PENDING) {
			throw AppException.badRequest("Connection request is no longer pending");
		}

		connection.setStatus(ConnectionStatus.ACCEPTED);
		return ConnectionDto.from(connectionRepository.save(connection));
	}

	@Override
	@Transactional
	public ConnectionDto rejectRequest(Long connectionId) {
		User currentUser = getAuthenticatedUser();
		Connection connection = connectionRepository.findWithUsersById(connectionId)
				.orElseThrow(() -> AppException.notFound("Connection request not found"));

		if (!connection.getAddressee().getId().equals(currentUser.getId())) {
			throw AppException.forbidden("Only the recipient can reject a connection request");
		}
		if (connection.getStatus() != ConnectionStatus.PENDING) {
			throw AppException.badRequest("Connection request is no longer pending");
		}

		connection.setStatus(ConnectionStatus.REJECTED);
		return ConnectionDto.from(connectionRepository.save(connection));
	}

	@Override
	@Transactional
	public void removeConnection(Long connectionId) {
		User currentUser = getAuthenticatedUser();
		Connection connection = connectionRepository.findWithUsersById(connectionId)
				.orElseThrow(() -> AppException.notFound("Connection not found"));

		boolean isParticipant = connection.getRequester().getId().equals(currentUser.getId())
				|| connection.getAddressee().getId().equals(currentUser.getId());
		if (!isParticipant) {
			throw AppException.forbidden("You do not have permission to remove this connection");
		}

		connectionRepository.delete(connection);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ConnectionDto> getMyConnections() {
		User currentUser = getAuthenticatedUser();
		return connectionRepository.findAcceptedConnections(currentUser.getId(), ConnectionStatus.ACCEPTED)
				.stream()
				.map(ConnectionDto::from)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<ConnectionDto> getPendingRequests() {
		User currentUser = getAuthenticatedUser();
		return connectionRepository.findIncomingPending(currentUser.getId(), ConnectionStatus.PENDING)
				.stream()
				.map(ConnectionDto::from)
				.toList();
	}

	private UserProfileDto mapUserProfile(User currentUser, User target) {
		if (currentUser.getId().equals(target.getId())) {
			return UserProfileDto.from(target, "SELF", null);
		}
		Optional<Connection> connOpt = connectionRepository.findBetweenUsers(currentUser.getId(), target.getId());
		if (connOpt.isEmpty()) {
			return UserProfileDto.from(target, "NONE", null);
		}
		Connection conn = connOpt.get();
		if (conn.getStatus() == ConnectionStatus.ACCEPTED) {
			return UserProfileDto.from(target, "ACCEPTED", conn.getId());
		}
		if (conn.getStatus() == ConnectionStatus.PENDING) {
			String label = conn.getRequester().getId().equals(currentUser.getId())
					? "PENDING_SENT"
					: "PENDING_RECEIVED";
			return UserProfileDto.from(target, label, conn.getId());
		}
		return UserProfileDto.from(target, "NONE", null);
	}

	private User getAuthenticatedUser() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
	}
}
