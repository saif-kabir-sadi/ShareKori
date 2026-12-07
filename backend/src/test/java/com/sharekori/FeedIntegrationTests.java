package com.sharekori;

import com.sharekori.dto.CreateNoteRequestDto;
import com.sharekori.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FeedIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void feedSupportsAllAndConnectionsScope() throws Exception {
		UserSession alice = register("feed_alice", "feed_alice@example.com", "Feed Alice");
		UserSession bob = register("feed_bob", "feed_bob@example.com", "Feed Bob");
		UserSession charlie = register("feed_charlie", "feed_charlie@example.com", "Feed Charlie");

		// Alice connects with Bob (not Charlie)
		MvcResult reqRes = mockMvc.perform(post("/api/connections/request/" + bob.id())
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isCreated())
				.andReturn();
		long connId = objectMapper.readTree(reqRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		mockMvc.perform(patch("/api/connections/" + connId + "/accept")
						.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isOk());

		// Bob uploads a resource
		MockMultipartFile bobFile = new MockMultipartFile(
				"file", "algo.pdf", MediaType.APPLICATION_PDF_VALUE, "Algo notes".getBytes(StandardCharsets.UTF_8)
		);
		mockMvc.perform(multipart("/api/resources")
						.file(bobFile)
						.param("title", "Bob Algo Notes")
						.param("subject", "Algorithms")
						.param("pointCost", "10")
						.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isCreated());

		// Charlie posts a note request
		CreateNoteRequestDto charlieReq = new CreateNoteRequestDto("Charlie Graph Request", null, "Algorithms", 5);
		mockMvc.perform(post("/api/requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(charlieReq))
						.header("Authorization", "Bearer " + charlie.token()))
				.andExpect(status().isCreated());

		// scope=all shows both
		mockMvc.perform(get("/api/feed")
						.param("scope", "all")
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[*].itemType", hasItem("RESOURCE")))
				.andExpect(jsonPath("$.data.items[*].itemType", hasItem("NOTE_REQUEST")));

		// scope=connections shows Bob's resource but NOT Charlie's request
		mockMvc.perform(get("/api/feed")
						.param("scope", "connections")
						.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[*].resource.title", hasItem("Bob Algo Notes")))
				.andExpect(jsonPath("$.data.items[*].noteRequest.title", not(hasItem("Charlie Graph Request"))));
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
