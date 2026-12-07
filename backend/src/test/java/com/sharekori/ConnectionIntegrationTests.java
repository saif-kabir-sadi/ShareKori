package com.sharekori;

import com.sharekori.dto.RegisterRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConnectionIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void userDiscoveryAndConnectionFlowWorks() throws Exception {
		UserSession alice = register("alice_conn", "alice_conn@example.com", "Alice Conn");
		UserSession bob = register("bob_conn", "bob_conn@example.com", "Bob Conn");

		// Alice discovers Bob
		mockMvc.perform(get("/api/users")
						.param("q", "bob_conn")
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].username").value("bob_conn"))
				.andExpect(jsonPath("$.data.items[0].connectionStatus").value("NONE"));

		// Alice sends connection request to Bob
		MvcResult reqRes = mockMvc.perform(post("/api/connections/request/" + bob.id())
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("PENDING"))
				.andReturn();

		long connectionId = objectMapper.readTree(reqRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		// Bob sees incoming pending request
		mockMvc.perform(get("/api/connections/pending")
						.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].id").value(connectionId))
				.andExpect(jsonPath("$.data[0].requesterUsername").value("alice_conn"));

		// Bob accepts request
		mockMvc.perform(patch("/api/connections/" + connectionId + "/accept")
						.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("ACCEPTED"));

		// Alice sees Bob in accepted connections
		mockMvc.perform(get("/api/connections")
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].addresseeUsername").value("bob_conn"));

		// Alice removes connection
		mockMvc.perform(delete("/api/connections/" + connectionId)
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isNoContent());
	}

	private UserSession register(String username, String email, String fullName) throws Exception {
		RegisterRequest request = new RegisterRequest(username, email, "Secret123", fullName, null);
		MvcResult result = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return new UserSession(
				root.path("data").path("user").path("id").asLong(),
				root.path("data").path("accessToken").asString()
		);
	}

	private record UserSession(long id, String token) {
	}
}
