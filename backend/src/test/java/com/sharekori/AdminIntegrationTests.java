package com.sharekori;

import com.sharekori.dto.CreateReportRequest;
import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.dto.ResolveReportRequest;
import com.sharekori.dto.UpdateResourceStatusRequest;
import com.sharekori.dto.UpdateUserStatusRequest;
import com.sharekori.dto.WarnUserRequest;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.ReportStatus;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.WarningSeverity;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.service.FileStorageService;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ResourceRepository resourceRepository;

	@Autowired
	private FileStorageService fileStorageService;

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
				.andExpect(jsonPath("$.data.totalUsers").isNumber())
				.andExpect(jsonPath("$.data.totalResources").isNumber())
				.andExpect(jsonPath("$.data.activeResources").isNumber())
				.andExpect(jsonPath("$.data.pendingReports").isNumber())
				.andExpect(jsonPath("$.data.totalDownloads").isNumber())
				.andExpect(jsonPath("$.data.recentActivity[0].type").value("RESOURCE_REPORTED"))
				.andExpect(jsonPath("$.data.recentActivity[0].actorUsername").value("adm_reporter"))
				.andExpect(jsonPath("$.data.recentActivity[0].target").value("Vulgar Notes"));

		// Admin resolves report with one-click warn & hide
		ResolveReportRequest resolveReq = new ResolveReportRequest(
				ReportStatus.REVIEWED,
				true,
				true,
				WarningSeverity.HIGH,
				"Do not share vulgar materials"
		);
		String resolution = objectMapper.writeValueAsString(resolveReq);
		Callable<MvcResult> review = () -> mockMvc.perform(patch("/api/admin/reports/" + reportId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(resolution)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("REVIEWED"))
				.andReturn();
		try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
			for (var result : executor.invokeAll(List.of(review, review))) {
				result.get();
			}
		}

		ResolveReportRequest dismiss = new ResolveReportRequest(ReportStatus.DISMISSED, false, false, null, null);
		mockMvc.perform(patch("/api/admin/reports/" + reportId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(dismiss))
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/resources").param("q", "Vulgar Notes")
						.header("Authorization", "Bearer " + reporter.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items", hasSize(0)));

		// Uploader sees warning and acknowledges it
		MvcResult warnRes = mockMvc.perform(get("/api/warnings/me")
						.header("Authorization", "Bearer " + uploader.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(1)))
				.andExpect(jsonPath("$.data[0].reason").value("Do not share vulgar materials"))
				.andExpect(jsonPath("$.data[0].acknowledged").value(false))
				.andReturn();
		long warningId = objectMapper.readTree(warnRes.getResponse().getContentAsString())
				.path("data").get(0).path("id").asLong();

		mockMvc.perform(get("/api/admin/dashboard")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.recentActivity[0].id").value((int) warningId))
				.andExpect(jsonPath("$.data.recentActivity[0].type").value("USER_WARNED"))
				.andExpect(jsonPath("$.data.recentActivity[0].actorUsername").value("admin"))
				.andExpect(jsonPath("$.data.recentActivity[0].target").value("adm_uploader"))
				.andExpect(jsonPath("$.data.recentActivity[0].createdAt").isString())
				.andExpect(jsonPath("$.data.recentActivity[1].type").value("RESOURCE_REPORTED"));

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

	@Test
	void adminCanSearchWarnSuspendBanAndReactivateAnAccount() throws Exception {
		UserSession user = register("managed_user", "managed_user@example.com", "Managed User");
		String adminToken = loginAdmin();
		String adminAuth = "Bearer " + adminToken;
		String userAuth = "Bearer " + user.token();
		String userPath = "/api/admin/users/" + user.id();
		String credentials = objectMapper.writeValueAsString(new LoginRequest("managed_user", "Secret123"));

		WarnUserRequest warning = new WarnUserRequest("Please use the appropriate subject", WarningSeverity.MEDIUM, null, false);
		mockMvc.perform(post(userPath + "/warn")
						.header("Authorization", adminAuth)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(warning)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.severity").value("MEDIUM"));
		mockMvc.perform(get("/api/admin/users").param("q", "managed_user@example.com").param("size", "1")
						.header("Authorization", adminAuth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.items[0].warningCount").value(1))
				.andExpect(jsonPath("$.data.items[0].points").value(50))
				.andExpect(jsonPath("$.data.items[0].status").value("WARNED"));

		for (AccountStatus restricted : List.of(AccountStatus.SUSPENDED, AccountStatus.BANNED)) {
			mockMvc.perform(patch(userPath + "/status")
							.header("Authorization", adminAuth)
							.contentType(MediaType.APPLICATION_JSON)
							.content(objectMapper.writeValueAsString(new UpdateUserStatusRequest(restricted))))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.status").value(restricted.name()));
			mockMvc.perform(get("/api/auth/me").header("Authorization", userAuth))
					.andExpect(status().isUnauthorized());
			mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
					.andExpect(status().isForbidden());
		}

		mockMvc.perform(patch(userPath + "/status")
						.header("Authorization", adminAuth)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateUserStatusRequest(AccountStatus.ACTIVE))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("ACTIVE"))
				.andExpect(jsonPath("$.data.warningCount").value(1));
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
				.andExpect(status().isOk());
	}

	@Test
	void adminCanRestoreHiddenResourcesButDeletionRemovesTheFileAndIsFinal() throws Exception {
		UserSession owner = register("managed_owner", "managed_owner@example.com", "Managed Owner");
		UserSession viewer = register("managed_reader", "managed_reader@example.com", "Managed Reader");
		String adminAuth = "Bearer " + loginAdmin();
		String viewerAuth = "Bearer " + viewer.token();
		String title = "Resource Lifecycle Notes";
		MockMultipartFile file = new MockMultipartFile(
				"file", "lifecycle.txt", MediaType.TEXT_PLAIN_VALUE, "Notes".getBytes(StandardCharsets.UTF_8)
		);
		MvcResult upload = mockMvc.perform(multipart("/api/resources")
						.file(file)
						.param("title", title)
						.param("subject", "Testing")
						.param("pointCost", "0")
						.header("Authorization", "Bearer " + owner.token()))
				.andExpect(status().isCreated())
				.andReturn();
		long id = objectMapper.readTree(upload.getResponse().getContentAsString()).path("data").path("id").asLong();
		String statusPath = "/api/admin/resources/" + id + "/status";
		String downloadPath = "/api/resources/" + id + "/download";
		String storedName = resourceRepository.findById(id).orElseThrow().getStoredFileName();
		Path storedFile = fileStorageService.loadAsResource(storedName).getFile().toPath();

		mockMvc.perform(patch(statusPath)
						.header("Authorization", adminAuth)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateResourceStatusRequest(ResourceStatus.HIDDEN))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("HIDDEN"));
		assertTrue(Files.exists(storedFile));
		mockMvc.perform(get(downloadPath).header("Authorization", viewerAuth))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/admin/resources").param("q", title).param("status", "HIDDEN").param("size", "1")
						.header("Authorization", adminAuth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.items[0].fileName").value("lifecycle.txt"));

		mockMvc.perform(patch(statusPath)
						.header("Authorization", adminAuth)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateResourceStatusRequest(ResourceStatus.ACTIVE))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("ACTIVE"));
		mockMvc.perform(get(downloadPath).header("Authorization", viewerAuth))
				.andExpect(status().isOk())
				.andExpect(content().string("Notes"));

		for (int attempt = 0; attempt < 2; attempt++) {
			mockMvc.perform(patch(statusPath)
							.header("Authorization", adminAuth)
							.contentType(MediaType.APPLICATION_JSON)
							.content(objectMapper.writeValueAsString(new UpdateResourceStatusRequest(ResourceStatus.DELETED))))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.status").value("DELETED"));
			assertFalse(Files.exists(storedFile));
		}
		for (ResourceStatus next : List.of(ResourceStatus.ACTIVE, ResourceStatus.HIDDEN)) {
			mockMvc.perform(patch(statusPath)
							.header("Authorization", adminAuth)
							.contentType(MediaType.APPLICATION_JSON)
							.content(objectMapper.writeValueAsString(new UpdateResourceStatusRequest(next))))
					.andExpect(status().isConflict());
		}
		WarnUserRequest warning = new WarnUserRequest("Warning about the deleted resource", WarningSeverity.HIGH, id, true);
		mockMvc.perform(post("/api/admin/users/" + owner.id() + "/warn")
						.header("Authorization", adminAuth)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(warning)))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/admin/resources").param("q", title).param("status", "DELETED")
						.header("Authorization", adminAuth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1));
		mockMvc.perform(get(downloadPath).header("Authorization", adminAuth))
				.andExpect(status().isNotFound());
	}

	@Test
	void dashboardReturnsOnlyFiveLatestActivities() throws Exception {
		UserSession user = register("overview_user", "overview_user@example.com", "Overview User");
		String adminToken = loginAdmin();
		WarnUserRequest warning = new WarnUserRequest(
				"Dashboard activity check", WarningSeverity.LOW, null, false
		);
		long latestWarningId = 0;
		for (int index = 0; index < 6; index++) {
			MvcResult response = mockMvc.perform(post("/api/admin/users/" + user.id() + "/warn")
							.header("Authorization", "Bearer " + adminToken)
							.contentType(MediaType.APPLICATION_JSON)
							.content(objectMapper.writeValueAsString(warning)))
					.andExpect(status().isOk())
					.andReturn();
			latestWarningId = objectMapper.readTree(response.getResponse().getContentAsString())
					.path("data").path("id").asLong();
		}

		mockMvc.perform(get("/api/admin/dashboard")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.recentActivity", hasSize(5)))
				.andExpect(jsonPath("$.data.recentActivity[0].id").value((int) latestWarningId))
				.andExpect(jsonPath("$.data.recentActivity[0].target").value("overview_user"));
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
