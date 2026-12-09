package com.sharekori;

import com.sharekori.dto.CreateReportRequest;
import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.dto.ResolveReportRequest;
import com.sharekori.dto.UpdateUserStatusRequest;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.ReportStatus;
import com.sharekori.model.WarningSeverity;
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
class AdminIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void adminModerationWarnHideAndSuspendFlowWorks() throws Exception {
		UserSession uploader = register("adm_uploader", "adm_uploader@example.com", "Bad Uploader");
		UserSession reporter = register("adm_reporter", "adm_reporter@example.com", "Good Reporter");
		String adminToken = loginAdmin();

		// Regular user forbidden from admin endpoint
		mockMvc.perform(get("/api/admin/dashboard")
						.header("Authorization", "Bearer " + reporter.token()))
				.andExpect(status().isForbidden());

		// Uploader shares a resource
		MockMultipartFile file = new MockMultipartFile(
				"file", "vulgar.pdf", MediaType.APPLICATION_PDF_VALUE, "Bad file".getBytes(StandardCharsets.UTF_8)
		);
		MvcResult uploadRes = mockMvc.perform(multipart("/api/resources")
						.file(file)
						.param("title", "Vulgar Notes")
						.param("subject", "Misc")
						.param("pointCost", "10")
						.header("Authorization", "Bearer " + uploader.token()))
				.andExpect(status().isCreated())
				.andReturn();
		long resourceId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		// Reporter reports it
		MvcResult repRes = mockMvc.perform(post("/api/resources/" + resourceId + "/report")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateReportRequest("Vulgar content shared")))
						.header("Authorization", "Bearer " + reporter.token()))
				.andExpect(status().isCreated())
				.andReturn();
		long reportId = objectMapper.readTree(repRes.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		// Admin checks dashboard
		mockMvc.perform(get("/api/admin/dashboard")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pendingReports").isNumber());

		// Admin resolves report with one-click warn & hide
		ResolveReportRequest resolveReq = new ResolveReportRequest(
				ReportStatus.REVIEWED,
				true,
				true,
				WarningSeverity.HIGH,
				"Do not share vulgar materials"
		);
		mockMvc.perform(patch("/api/admin/reports/" + reportId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(resolveReq))
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("REVIEWED"));

		// Uploader sees warning and acknowledges it
		MvcResult warnRes = mockMvc.perform(get("/api/warnings/me")
						.header("Authorization", "Bearer " + uploader.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].reason").value("Do not share vulgar materials"))
				.andExpect(jsonPath("$.data[0].acknowledged").value(false))
				.andReturn();
		long warningId = objectMapper.readTree(warnRes.getResponse().getContentAsString())
				.path("data").get(0).path("id").asLong();

		mockMvc.perform(patch("/api/warnings/" + warningId + "/acknowledge")
						.header("Authorization", "Bearer " + uploader.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.acknowledged").value(true));

		// Admin suspends uploader
		mockMvc.perform(patch("/api/admin/users/" + uploader.id() + "/status")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateUserStatusRequest(AccountStatus.SUSPENDED)))
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SUSPENDED"));

		// Suspended user's token is now rejected
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + uploader.token()))
				.andExpect(status().isUnauthorized());
	}

	private String loginAdmin() throws Exception {
		MvcResult res = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest("admin", "Admin@12345"))))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString())
				.path("data").path("accessToken").asString();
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
