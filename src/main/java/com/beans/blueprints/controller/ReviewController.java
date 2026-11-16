package com.beans.blueprints.controller;

import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.ReviewRequest;
import com.beans.blueprints.dto.ReviewResponse;
import com.beans.blueprints.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Reviews are addressed both under their post (create/list) and directly (edit/like), so full paths are used. */
@RestController
public class ReviewController {

    private static final String USER_HEADER = "X-User-Id";

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/posts/{postId}/reviews")
    public ResponseEntity<ReviewResponse> create(@PathVariable("postId") Long postId,
                                                 @RequestHeader(USER_HEADER) Long callerId,
                                                 @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(postId, callerId, request));
    }

    @GetMapping("/api/posts/{postId}/reviews")
    public PageResponse<ReviewResponse> list(
            @PathVariable("postId") Long postId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return reviewService.listByPost(postId, pageable);
    }

    @PutMapping("/api/reviews/{id}")
    public ReviewResponse update(@PathVariable("id") Long id,
                                 @RequestHeader(USER_HEADER) Long callerId,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.update(id, callerId, request);
    }

    @PostMapping("/api/reviews/{id}/likes")
    public LikeResponse like(@PathVariable("id") Long id, @RequestHeader(USER_HEADER) Long callerId) {
        return reviewService.like(id, callerId);
    }

    @DeleteMapping("/api/reviews/{id}/likes")
    public LikeResponse unlike(@PathVariable("id") Long id, @RequestHeader(USER_HEADER) Long callerId) {
        return reviewService.unlike(id, callerId);
    }
}
