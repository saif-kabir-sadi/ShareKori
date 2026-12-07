package com.sharekori.service;

import com.sharekori.dto.FeedItemDto;
import com.sharekori.dto.PageResponse;

public interface FeedService {

	PageResponse<FeedItemDto> getFeed(String scope, int page, int size);
}
