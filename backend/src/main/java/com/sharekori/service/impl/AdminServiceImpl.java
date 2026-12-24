package com.sharekori.service.impl;

import com.sharekori.dto.AdminActivityDto;
import com.sharekori.dto.AdminDashboardDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ReportDto;
import com.sharekori.dto.ResolveReportRequest;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.UpdateResourceStatusRequest;
import com.sharekori.dto.UpdateUserStatusRequest;
import com.sharekori.dto.UserDto;
import com.sharekori.dto.WarnUserRequest;
import com.sharekori.dto.WarningDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.AccountStatus;
import com.sharekori.model.Report;
import com.sharekori.model.ReportStatus;
import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.User;
import com.sharekori.model.Warning;
import com.sharekori.model.WarningSeverity;
import com.sharekori.repository.ReportRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.repository.WarningRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.AdminService;
import com.sharekori.service.ResourceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class AdminServiceImpl implements AdminService {

	private static final int RECENT_ACTIVITY_LIMIT = 5;

	private final UserRepository userRepository;
	private final ResourceRepository resourceRepository;
	private final ReportRepository reportRepository;
	private final WarningRepository warningRepository;
	private final ResourceService resourceService;

	public AdminServiceImpl(
			UserRepository userRepository,
			ResourceRepository resourceRepository,
			ReportRepository reportRepository,
			WarningRepository warningRepository,
			ResourceService resourceService
	) {
		this.userRepository = userRepository;
		this.resourceRepository = resourceRepository;
		this.reportRepository = reportRepository;
		this.warningRepository = warningRepository;
		this.resourceService = resourceService;
	}

	@Override
	@Transactional(readOnly = true)
	public AdminDashboardDto getDashboardStats() {
		return new AdminDashboardDto(
				userRepository.count(),
				resourceRepository.countByStatus(ResourceStatus.ACTIVE),
				resourceRepository.count(),
				reportRepository.countByStatus(ReportStatus.PENDING),
				resourceRepository.sumAllDownloads(),
				getRecentActivity()
		);
	}

	private List<AdminActivityDto> getRecentActivity() {
		Pageable latest = PageRequest.of(0, RECENT_ACTIVITY_LIMIT);
		Stream<AdminActivityDto> reports = reportRepository.findByOrderByCreatedAtDescIdDesc(latest)
				.stream().map(AdminActivityDto::from);
		Stream<AdminActivityDto> warnings = warningRepository.findByOrderByCreatedAtDescIdDesc(latest)
				.stream().map(AdminActivityDto::from);
		return Stream.concat(reports, warnings)
				.sorted(Comparator.comparing(AdminActivityDto::createdAt).reversed()
						.thenComparing(AdminActivityDto::type)
						.thenComparing(AdminActivityDto::id, Comparator.reverseOrder()))
				.limit(RECENT_ACTIVITY_LIMIT)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserDto> listUsers(String query, Pageable pageable) {
		String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;
		Page<UserDto> page = userRepository.searchAllUsers(cleanQuery, pageable).map(UserDto::from);
		return PageResponse.from(page);
	}

	@Override
	@Transactional
	public UserDto updateUserStatus(Long userId, UpdateUserStatusRequest request) {
		User admin = getAuthenticatedAdmin();
		if (admin.getId().equals(userId)) {
			throw AppException.badRequest("You cannot change your own account status");
		}
		User target = userRepository.findById(userId)
				.orElseThrow(() -> AppException.notFound("User not found"));

		target.setStatus(request.status());
		return UserDto.from(userRepository.save(target));
	}

	@Override
	@Transactional
	public WarningDto warnUser(Long userId, WarnUserRequest request) {
		User admin = getAuthenticatedAdmin();
		if (admin.getId().equals(userId)) {
			throw AppException.badRequest("You cannot warn yourself");
		}
		User target = userRepository.findById(userId)
				.orElseThrow(() -> AppException.notFound("User not found"));

		Resource resource = null;
		if (request.resourceId() != null) {
			resource = request.hideResource() ? hideIfActive(request.resourceId())
					: resourceRepository.findWithUploaderById(request.resourceId())
							.orElseThrow(() -> AppException.notFound("Resource not found"));
		}

		Warning warning = issueWarning(target, admin, resource, request.reason().trim(), request.severity());
		return WarningDto.from(warning);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<ResourceDto> listResources(ResourceStatus status, String query, Pageable pageable) {
		String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;
		Page<ResourceDto> page = resourceRepository.findAdminResources(status, cleanQuery, pageable)
				.map(r -> ResourceDto.from(r, true));
		return PageResponse.from(page);
	}

	@Override
	@Transactional
	public ResourceDto updateResourceStatus(Long resourceId, UpdateResourceStatusRequest request) {
		return resourceService.updateResourceStatus(resourceId, request.status());
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<ReportDto> listReports(ReportStatus status, Pageable pageable) {
		Page<ReportDto> page = reportRepository.findByOptionalStatus(status, pageable).map(ReportDto::from);
		return PageResponse.from(page);
	}

	@Override
	@Transactional
	public ReportDto resolveReport(Long reportId, ResolveReportRequest request) {
		User admin = getAuthenticatedAdmin();
		if (request.status() == ReportStatus.PENDING) {
			throw AppException.badRequest("Report must be resolved as REVIEWED or DISMISSED");
		}

		Report report = reportRepository.findByIdForUpdate(reportId)
				.orElseThrow(() -> AppException.notFound("Report not found"));

		if (report.getStatus() == request.status()) {
			return ReportDto.from(report);
		}
		if (report.getStatus() != ReportStatus.PENDING) {
			throw AppException.conflict("This report has already been resolved");
		}

		report.setStatus(request.status());

		Resource resource = report.getResource();
		if (request.hideResource()) {
			resource = hideIfActive(resource.getId());
		}

		if (request.warnUploader()) {
			String reason = (request.warningReason() != null && !request.warningReason().isBlank())
					? request.warningReason().trim()
					: "Your uploaded resource \"" + resource.getTitle() + "\" violated community guidelines: " + report.getReason();
			WarningSeverity severity = request.severity() != null ? request.severity() : WarningSeverity.HIGH;
			String boundedReason = reason.length() <= 500 ? reason : report.getReason();
			issueWarning(resource.getUploader(), admin, resource, boundedReason, severity);
		}

		return ReportDto.from(report);
	}

	private Resource hideIfActive(Long resourceId) {
		Resource resource = resourceRepository.findByIdForUpdate(resourceId)
				.orElseThrow(() -> AppException.notFound("Resource not found"));
		if (resource.getStatus() == ResourceStatus.ACTIVE) {
			resource.setStatus(ResourceStatus.HIDDEN);
		}
		return resource;
	}

	private Warning issueWarning(User target, User admin, Resource resource, String reason, WarningSeverity severity) {
		target.setWarningCount(target.getWarningCount() + 1);
		if (target.getStatus() == AccountStatus.ACTIVE) {
			target.setStatus(AccountStatus.WARNED);
		}
		userRepository.save(target);
		return warningRepository.save(new Warning(target, admin, resource, reason, severity));
	}

	private User getAuthenticatedAdmin() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated admin not found"));
	}
}
