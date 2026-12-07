package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.FeedItemDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.service.FeedService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feed")
public class FeedController {

	private final FeedService feedService;

	public FeedController(FeedService feedService) {
		this.feedService = feedService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<FeedItemDto>>> getFeed(
			@RequestParam(defaultValue = "all") String scope,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size
	) {
		return ResponseEntity.ok(ApiResponse.ok(feedService.getFeed(scope, page, size)));
	}
}
