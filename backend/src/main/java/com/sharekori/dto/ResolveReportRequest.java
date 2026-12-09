package com.sharekori.dto;

import com.sharekori.model.ReportStatus;
import com.sharekori.model.WarningSeverity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveReportRequest(
		@NotNull(message = "Report status is required")
		ReportStatus status,

		boolean warnUploader,

		boolean hideResource,

		WarningSeverity severity,

		@Size(max = 500, message = "Warning reason must not exceed 500 characters")
		String warningReason
) {
}
