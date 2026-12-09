package com.sharekori.service.impl;

import com.sharekori.dto.CreateReportRequest;
import com.sharekori.dto.ReportDto;
import com.sharekori.dto.WarningDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.Report;
import com.sharekori.model.ReportStatus;
import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.User;
import com.sharekori.model.Warning;
import com.sharekori.repository.ReportRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.repository.WarningRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.ModerationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ModerationServiceImpl implements ModerationService {

	private final ReportRepository reportRepository;
	private final WarningRepository warningRepository;
	private final ResourceRepository resourceRepository;
	private final UserRepository userRepository;

	public ModerationServiceImpl(
			ReportRepository reportRepository,
			WarningRepository warningRepository,
			ResourceRepository resourceRepository,
			UserRepository userRepository
	) {
		this.reportRepository = reportRepository;
		this.warningRepository = warningRepository;
		this.resourceRepository = resourceRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional
	public ReportDto reportResource(Long resourceId, CreateReportRequest request) {
		User reporter = getAuthenticatedUser();
		Resource resource = resourceRepository.findWithUploaderById(resourceId)
				.orElseThrow(() -> AppException.notFound("Resource not found"));

		if (resource.getStatus() != ResourceStatus.ACTIVE) {
			throw AppException.badRequest("Only active resources can be reported");
		}
		if (resource.getUploader().getId().equals(reporter.getId())) {
			throw AppException.badRequest("You cannot report your own resource");
		}
		if (reportRepository.existsByReporterIdAndResourceIdAndStatus(
				reporter.getId(), resourceId, ReportStatus.PENDING)) {
			throw AppException.conflict("You already have a pending report for this resource");
		}

		Report saved = reportRepository.save(new Report(reporter, resource, request.reason().trim()));
		return ReportDto.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public List<WarningDto> getMyWarnings() {
		User currentUser = getAuthenticatedUser();
		return warningRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId())
				.stream()
				.map(WarningDto::from)
				.toList();
	}

	@Override
	@Transactional
	public WarningDto acknowledgeWarning(Long warningId) {
		User currentUser = getAuthenticatedUser();
		Warning warning = warningRepository.findWithDetailsById(warningId)
				.orElseThrow(() -> AppException.notFound("Warning not found"));

		if (!warning.getUser().getId().equals(currentUser.getId())) {
			throw AppException.forbidden("You can only acknowledge your own warnings");
		}

		warning.setAcknowledged(true);
		return WarningDto.from(warningRepository.save(warning));
	}

	private User getAuthenticatedUser() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
	}
}
