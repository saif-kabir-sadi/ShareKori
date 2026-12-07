package com.sharekori;

import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndPointsIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Test
	void registerAwards50PointsAndAllowsMeAndPointHistory() throws Exception {
		RegisterRequest request = new RegisterRequest(
				"saif_user",
				"saif@example.com",
				"Secret123",
				"Saif Kabir",
				"CS Student"
		);

		MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.data.user.username").value("saif_user"))
				.andExpect(jsonPath("$.data.user.role").value("USER"))
				.andExpect(jsonPath("$.data.user.points").value(50))
				.andReturn();

		JsonNode root = objectMapper.readTree(registerResult.getResponse().getContentAsString());
		String token = root.path("data").path("accessToken").asString();
		assertThat(token).isNotBlank();

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.username").value("saif_user"))
				.andExpect(jsonPath("$.data.points").value(50));

		mockMvc.perform(get("/api/points/history")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].amount").value(50))
				.andExpect(jsonPath("$.data.items[0].type").value("SIGNUP_BONUS"));
	}

	@Test
	void unauthenticatedMeReturns401AndSeededAdminCanLogin() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false));

		assertThat(userRepository.existsByRole(Role.ADMIN)).isTrue();

		LoginRequest adminLogin = new LoginRequest("admin", "Admin@12345");
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(adminLogin)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.role").value("ADMIN"));
	}

	@Test
	void bannedUserCannotLogin() throws Exception {
		RegisterRequest request = new RegisterRequest(
				"banned_user",
				"banned@example.com",
				"Secret123",
				"Banned User",
				null
		);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated());

		User user = userRepository.findByUsernameIgnoreCase("banned_user").orElseThrow();
		user.setStatus(AccountStatus.BANNED);
		userRepository.save(user);

		LoginRequest login = new LoginRequest("banned_user", "Secret123");
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(login)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false));
	}
}
