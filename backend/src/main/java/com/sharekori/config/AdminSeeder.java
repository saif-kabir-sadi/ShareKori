package com.sharekori.config;

import com.sharekori.model.AccountStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AppProperties appProperties;

	public AdminSeeder(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AppProperties appProperties
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.appProperties = appProperties;
	}

	@Override
	public void run(String... args) {
		if (userRepository.existsByRole(Role.ADMIN)) {
			return;
		}

		AppProperties.Admin adminCfg = appProperties.admin();
		if (userRepository.existsByUsernameIgnoreCase(adminCfg.username())
				|| userRepository.existsByEmailIgnoreCase(adminCfg.email())) {
			log.warn("Admin seed skipped: username or email already exists");
			return;
		}

		User admin = new User();
		admin.setUsername(adminCfg.username());
		admin.setEmail(adminCfg.email().toLowerCase());
		admin.setPasswordHash(passwordEncoder.encode(adminCfg.password()));
		admin.setFullName(adminCfg.fullName());
		admin.setRole(Role.ADMIN);
		admin.setStatus(AccountStatus.ACTIVE);
		admin.setPoints(1000);
		admin.setWarningCount(0);

		userRepository.save(admin);
		log.info("Seeded default ADMIN user: {}", admin.getUsername());
	}
}
