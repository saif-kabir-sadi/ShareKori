package com.sharekori.service.impl;

import com.sharekori.dto.AuthResponse;
import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.dto.UserDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.PointTransactionType;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.JwtService;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.AuthService;
import com.sharekori.service.PointService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

	private static final int SIGNUP_BONUS_POINTS = 50;

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final PointService pointService;

	public AuthServiceImpl(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			PointService pointService
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.pointService = pointService;
	}

	@Override
	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String username = request.username().trim();
		String email = request.email().trim().toLowerCase();

		if (userRepository.existsByUsernameIgnoreCase(username)) {
			throw AppException.conflict("Username is already taken");
		}
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw AppException.conflict("Email is already registered");
		}

		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setFullName(request.fullName().trim());
		user.setBio(request.bio() != null ? request.bio().trim() : null);
		user.setRole(Role.USER);
		user.setStatus(AccountStatus.ACTIVE);
		user.setPoints(0);
		user.setWarningCount(0);

		User savedUser = userRepository.save(user);
		pointService.recordTransaction(
				savedUser,
				SIGNUP_BONUS_POINTS,
				PointTransactionType.SIGNUP_BONUS,
				savedUser.getId(),
				"Welcome bonus for joining ShareKori"
		);

		String token = jwtService.generateToken(savedUser);
		return AuthResponse.bearer(token, UserDto.from(savedUser));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		String identifier = request.usernameOrEmail().trim();
		User user = userRepository.findByUsernameIgnoreCase(identifier)
				.or(() -> userRepository.findByEmailIgnoreCase(identifier))
				.orElseThrow(() -> AppException.unauthorized("Invalid username/email or password"));

		if (user.getStatus() == AccountStatus.BANNED) {
			throw AppException.forbidden("Your account has been permanently banned");
		}
		if (user.getStatus() == AccountStatus.SUSPENDED) {
			throw AppException.forbidden("Your account is currently suspended. Please contact an administrator");
		}
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw AppException.unauthorized("Invalid username/email or password");
		}

		String token = jwtService.generateToken(user);
		return AuthResponse.bearer(token, UserDto.from(user));
	}

	@Override
	@Transactional(readOnly = true)
	public UserDto getCurrentUser() {
		String username = SecurityUtils.currentUsername();
		User user = userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
		return UserDto.from(user);
	}
}
