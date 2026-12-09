package com.sharekori.service;

import com.sharekori.dto.CreateReportRequest;
import com.sharekori.dto.ReportDto;
import com.sharekori.dto.WarningDto;

import java.util.List;

public interface ModerationService {

	ReportDto reportResource(Long resourceId, CreateReportRequest request);

	List<WarningDto> getMyWarnings();

	WarningDto acknowledgeWarning(Long warningId);
}
