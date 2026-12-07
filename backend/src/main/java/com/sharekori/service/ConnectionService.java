package com.sharekori.service;

import com.sharekori.dto.ConnectionDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.UserProfileDto;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ConnectionService {

	PageResponse<UserProfileDto> discoverUsers(String query, Pageable pageable);

	UserProfileDto getUserProfile(Long userId);

	PageResponse<ResourceDto> getUserResources(Long userId, Pageable pageable);

	ConnectionDto sendRequest(Long targetUserId);

	ConnectionDto acceptRequest(Long connectionId);

	ConnectionDto rejectRequest(Long connectionId);

	void removeConnection(Long connectionId);

	List<ConnectionDto> getMyConnections();

	List<ConnectionDto> getPendingRequests();
}
