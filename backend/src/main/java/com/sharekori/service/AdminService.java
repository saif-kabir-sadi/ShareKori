package com.sharekori.service;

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
import com.sharekori.model.ReportStatus;
import com.sharekori.model.ResourceStatus;
import org.springframework.data.domain.Pageable;

public interface AdminService {

	AdminDashboardDto getDashboardStats();

	PageResponse<UserDto> listUsers(String query, Pageable pageable);

	UserDto updateUserStatus(Long userId, UpdateUserStatusRequest request);

	WarningDto warnUser(Long userId, WarnUserRequest request);

	PageResponse<ResourceDto> listResources(ResourceStatus status, String query, Pageable pageable);

	ResourceDto updateResourceStatus(Long resourceId, UpdateResourceStatusRequest request);

	PageResponse<ReportDto> listReports(ReportStatus status, Pageable pageable);

	ReportDto resolveReport(Long reportId, ResolveReportRequest request);
}
