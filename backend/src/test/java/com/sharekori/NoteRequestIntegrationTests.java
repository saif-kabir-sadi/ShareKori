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

		mockMvc.perform(multipart("/api/requests/" + requestId + "/fulfill")
						.file(file)
						.param("pointCost", "10")
						.header("Authorization", "Bearer " + helperToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("FULFILLED"))
				.andExpect(jsonPath("$.data.fulfilledByUsername").value("helper_user"));

		// Helper started with 50, got +20 upload + 15 bounty = 85
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + helperToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(85));

		// Create another request and close it
		MvcResult createRes2 = mockMvc.perform(post("/api/requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(createDto))
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isCreated())
				.andReturn();

		long requestId2 = objectMapper.readTree(createRes2.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		mockMvc.perform(patch("/api/requests/" + requestId2 + "/close")
						.header("Authorization", "Bearer " + requesterToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("CLOSED"));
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
