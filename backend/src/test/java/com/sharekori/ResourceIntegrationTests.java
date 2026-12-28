package com.sharekori;

import com.sharekori.config.AppProperties;
import com.sharekori.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AppProperties appProperties;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void uploadUnlockDownloadAndDeleteFlowWorksAtomically() throws Exception {
		String uploaderToken = registerAndGetToken("uploader1", "uploader1@example.com", "Uploader One");
		String buyerToken = registerAndGetToken("buyer1", "buyer1@example.com", "Buyer One");

		MockMultipartFile file = new MockMultipartFile(
				"file",
				"os-notes.txt",
				MediaType.APPLICATION_OCTET_STREAM_VALUE,
				"Operating Systems Chapter 1 Notes".getBytes(StandardCharsets.UTF_8)
		);

		MvcResult uploadResult = mockMvc.perform(multipart("/api/resources")
						.file(file)
						.param("title", "OS Lecture 1 Notes")
						.param("description", "Processes and Threads summary")
						.param("subject", "Operating Systems")
						.param("tags", "os,threads,cs")
						.param("pointCost", "15")
						.header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.title").value("OS Lecture 1 Notes"))
				.andExpect(jsonPath("$.data.fileType").value("text/plain"))
				.andExpect(jsonPath("$.data.pointCost").value(15))
				.andReturn();

		long resourceId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		// Uploader earned +20 (50 + 20 = 70)
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(70));

		// Buyer cannot download before unlocking
		mockMvc.perform(get("/api/resources/" + resourceId + "/download")
						.header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isForbidden());

		Callable<MvcResult> unlock = () -> mockMvc.perform(post("/api/resources/" + resourceId + "/unlock")
						.header("Authorization", "Bearer " + buyerToken))
				.andReturn();
		try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
			var attempts = executor.invokeAll(List.of(unlock, unlock));
			var first = attempts.get(0).get().getResponse();
			var second = attempts.get(1).get().getResponse();
			assertThat(List.of(first.getStatus(), second.getStatus())).containsExactlyInAnyOrder(200, 409);
			var success = first.getStatus() == 200 ? first : second;
			assertThat(objectMapper.readTree(success.getContentAsString())
					.path("data").path("remainingPoints").asInt()).isEqualTo(35);
		}
		mockMvc.perform(get("/api/points/history").header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.items[0].type").value("RESOURCE_UNLOCK_SPEND"));
		mockMvc.perform(get("/api/points/history").header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(3))
				.andExpect(jsonPath("$.data.items[0].type").value("RESOURCE_UNLOCK_ROYALTY"));

		// Uploader received +5 royalty (70 + 5 = 75)
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(75));

		// Buyer can now download
		MvcResult downloadResult = mockMvc.perform(get("/api/resources/" + resourceId + "/download")
						.header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("os-notes.txt")))
				.andReturn();

		assertThat(downloadResult.getResponse().getContentAsString())
				.isEqualTo("Operating Systems Chapter 1 Notes");

		// Search returns unlockedByCurrentUser = true and downloadCount = 1
		mockMvc.perform(get("/api/resources")
						.param("q", "Lecture")
						.header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].unlockedByCurrentUser").value(true))
				.andExpect(jsonPath("$.data.items[0].downloadCount").value(1));
		mockMvc.perform(get("/api/resources")
						.param("subject", " operating systems ")
						.header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[*].title", org.hamcrest.Matchers.hasItem("OS Lecture 1 Notes")));

		// Non-owner cannot delete
		mockMvc.perform(delete("/api/resources/" + resourceId)
						.header("Authorization", "Bearer " + buyerToken))
				.andExpect(status().isForbidden());

		// Owner can delete
		mockMvc.perform(delete("/api/resources/" + resourceId)
						.header("Authorization", "Bearer " + uploaderToken))
				.andExpect(status().isNoContent());
	}

	@Test
	void invalidUploadsAndRolledBackUploadsLeaveNoFileResourceOrPointsEntry() throws Exception {
		String token = registerAndGetToken("upload_validation", "upload_validation@example.com", "Upload Validation");
		var originalFiles = uploadedFiles();
		byte[] content = "Study notes".getBytes(StandardCharsets.UTF_8);
		MockMultipartFile mismatched = new MockMultipartFile("file", "invalid.pdf", MediaType.APPLICATION_PDF_VALUE, content);
		MockMultipartFile valid = new MockMultipartFile("file", "valid.txt", MediaType.TEXT_PLAIN_VALUE, content);

		mockMvc.perform(multipart("/api/resources").file(mismatched)
						.param("title", "Validation rollback notes").param("subject", "Testing")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("File content does not match .pdf format"));
		mockMvc.perform(multipart("/api/resources").file(valid)
						.param("title", "Validation rollback notes").param("subject", "Testing")
						.param("tags", "t".repeat(251))
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Tags must not exceed 250 characters"));
		assertThat(uploadedFiles()).isEqualTo(originalFiles);
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(50));

		// Force a failure after the file and resource are written.
		jdbcTemplate.update("UPDATE users SET points = ? WHERE username = ?", Integer.MAX_VALUE, "upload_validation");
		mockMvc.perform(multipart("/api/resources").file(valid)
						.param("title", "Validation rollback notes").param("subject", "Testing")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Points balance limit exceeded"));
		assertThat(uploadedFiles()).isEqualTo(originalFiles);
		mockMvc.perform(get("/api/resources").param("q", "Validation rollback notes").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));
		mockMvc.perform(get("/api/points/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1));
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.points").value(Integer.MAX_VALUE));
	}

	private List<Path> uploadedFiles() throws Exception {
		try (var files = Files.list(Path.of(appProperties.storage().uploadDir()))) {
			return files.sorted().toList();
		}
	}

	private String registerAndGetToken(String username, String email, String fullName) throws Exception {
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
