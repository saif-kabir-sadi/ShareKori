package com.sharekori;

import com.sharekori.dto.CreateReportRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ModerationIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void userCanReportResourceAndDuplicatePendingReportIsBlocked() throws Exception {
		String uploaderToken = register("rep_uploader", "rep_uploader@example.com", "Uploader");
		String reporterToken = register("rep_reporter", "rep_reporter@example.com", "Reporter");

		MockMultipartFile file = new MockMultipartFile(
				"file", "bad.pdf", MediaType.APPLICATION_PDF_VALUE, "Inappropriate content".getBytes(StandardCharsets.UTF_8)
		);
		MvcResult uploadRes = mockMvc.perform(multipart("/api/resources")
						.file(file)
						.param("title", "Suspicious Notes")
						.param("subject", "General")
						.param("pointCost", "5")
						.header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isCreated())
				.andReturn();

		long resourceId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		CreateReportRequest reportReq = new CreateReportRequest("Contains vulgar and off-topic content");

		mockMvc.perform(post("/api/resources/" + resourceId + "/report")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(reportReq))
						.header("Authorization", "Bearer " + reporterToken))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("PENDING"))
				.andExpect(jsonPath("$.data.uploaderUsername").value("rep_uploader"));

		// Duplicate pending report blocked
		mockMvc.perform(post("/api/resources/" + resourceId + "/report")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(reportReq))
						.header("Authorization", "Bearer " + reporterToken))
				.andExpect(status().isConflict());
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
