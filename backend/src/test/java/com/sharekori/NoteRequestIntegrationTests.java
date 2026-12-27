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
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoteRequestIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void createAndFulfillNoteRequestAwardsBonusPoints() throws Exception {
		String requesterToken = register("req_user", "req_user@example.com", "Requester");
		String helperToken = register("helper_user", "helper_user@example.com", "Helper");

		CreateNoteRequestDto createDto = new CreateNoteRequestDto(
				"Need DBMS Normalization Notes",
				"3NF and BCNF examples",
				"DBMS",
				15
		);

		MvcResult createRes = mockMvc.perform(post("/api/requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(createDto))
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("OPEN"))
				.andReturn();

		long requestId = objectMapper.readTree(createRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		MockMultipartFile file = new MockMultipartFile(
				"file",
				"dbms-3nf.pdf",
				MediaType.APPLICATION_PDF_VALUE,
				"DBMS 3NF and BCNF PDF".getBytes(StandardCharsets.UTF_8)
		);

		Callable<Integer> fulfill = () -> mockMvc.perform(multipart("/api/requests/" + requestId + "/fulfill")
						.file(file)
						.param("pointCost", "10")
						.header("Authorization", "Bearer " + helperToken))
				.andReturn().getResponse().getStatus();
		try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
			var attempts = executor.invokeAll(List.of(fulfill, fulfill));
			assertThat(List.of(attempts.get(0).get(), attempts.get(1).get())).containsExactlyInAnyOrder(200, 400);
		}
		mockMvc.perform(get("/api/requests").param("status", "FULFILLED").param("subject", "DBMS")
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].fulfilledByUsername").value("helper_user"));
		mockMvc.perform(get("/api/resources").param("q", createDto.title())
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1));

		// Helper started with 50, got +20 upload + 15 bounty = 85
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + helperToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(85));
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(50));
		mockMvc.perform(get("/api/points/history").header("Authorization", "Bearer " + helperToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(3))
				.andExpect(jsonPath("$.data.items[0].type").value("REQUEST_FULFILL_BONUS"))
				.andExpect(jsonPath("$.data.items[1].type").value("RESOURCE_UPLOAD"));

		// Create another request and close it
		MvcResult createRes2 = mockMvc.perform(post("/api/requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(createDto))
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isCreated())
				.andReturn();

		long requestId2 = objectMapper.readTree(createRes2.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		Callable<Integer> close = () -> mockMvc.perform(patch("/api/requests/" + requestId2 + "/close")
						.header("Authorization", "Bearer " + requesterToken))
				.andReturn().getResponse().getStatus();
		Callable<Integer> fulfillSecond = () -> mockMvc.perform(multipart("/api/requests/" + requestId2 + "/fulfill")
						.file(file)
						.param("title", "Alternate DBMS Notes")
						.header("Authorization", "Bearer " + helperToken))
				.andReturn().getResponse().getStatus();
		try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
			var attempts = executor.invokeAll(List.of(close, fulfillSecond));
			int closeStatus = attempts.get(0).get();
			assertThat(List.of(closeStatus, attempts.get(1).get())).containsExactlyInAnyOrder(200, 400);
			mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + helperToken))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.points").value(closeStatus == 200 ? 85 : 120));
			mockMvc.perform(get("/api/resources").param("q", "Alternate DBMS Notes")
							.header("Authorization", "Bearer " + requesterToken))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.totalElements").value(closeStatus == 200 ? 0 : 1));
		}
	}

	private String register(String username, String email, String fullName) throws Exception {
		RegisterRequest request = new RegisterRequest(username, email, "Secret123", fullName, null);
		MvcResult result = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asString();
	}
}
