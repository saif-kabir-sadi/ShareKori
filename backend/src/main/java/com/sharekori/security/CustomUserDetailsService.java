package com.sharekori.security;

import com.sharekori.model.AccountStatus;
import com.sharekori.model.User;
import com.sharekori.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	public CustomUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
		User user = userRepository.findByUsernameIgnoreCase(usernameOrEmail)
				.or(() -> userRepository.findByEmailIgnoreCase(usernameOrEmail))
				.orElseThrow(() -> new UsernameNotFoundException("User not found: " + usernameOrEmail));

		boolean locked = user.getStatus() == AccountStatus.BANNED || user.getStatus() == AccountStatus.SUSPENDED;
		return new org.springframework.security.core.userdetails.User(
				user.getUsername(),
				user.getPasswordHash(),
				true,
				true,
				true,
				!locked,
				List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
		);
	}
}
