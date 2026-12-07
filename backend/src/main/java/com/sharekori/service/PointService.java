package com.sharekori.service;

import com.sharekori.dto.PageResponse;
import com.sharekori.dto.PointTransactionDto;
import com.sharekori.model.PointTransactionType;
import com.sharekori.model.User;
import org.springframework.data.domain.Pageable;

public interface PointService {

	void recordTransaction(User user, int amount, PointTransactionType type, Long referenceId, String description);

	PageResponse<PointTransactionDto> getMyHistory(Pageable pageable);
}
