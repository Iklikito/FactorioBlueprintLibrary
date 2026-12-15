package com.beans.blueprints.controller;

import com.beans.blueprints.dto.LikeResponse;
import com.beans.blueprints.dto.PageResponse;
import com.beans.blueprints.dto.ReviewRequest;
import com.beans.blueprints.dto.ReviewResponse;
import com.beans.blueprints.security.AppUserDetails;
import com.beans.blueprints.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Reviews are addressed both under their post (create/list) and directly (edit/like), so full paths are used. */
@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "Review a post")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping("/api/posts/{postId}/reviews")
    public ResponseEntity<ReviewResponse> create(@PathVariable("postId") Long postId,
                                                 @AuthenticationPrincipal AppUserDetails caller,
                                                 @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(postId, caller.getId(), request));
    }

    @Operation(summary = "List reviews of a post")
    @GetMapping("/api/posts/{postId}/reviews")
    public PageResponse<ReviewResponse> list(
            @PathVariable("postId") Long postId,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return reviewService.listByPost(postId, pageable);
    }

    @Operation(summary = "Get a review")
    @GetMapping("/api/reviews/{id}")
    public ReviewResponse get(@PathVariable("id") Long id) {
        return reviewService.get(id);
    }

    @Operation(summary = "Delete your review")
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/api/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                       @AuthenticationPrincipal AppUserDetails caller) {
        reviewService.delete(id, caller.getId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Edit your review")
    @SecurityRequirement(name = "basicAuth")
    @PutMapping("/api/reviews/{id}")
    public ReviewResponse update(@PathVariable("id") Long id,
                                 @AuthenticationPrincipal AppUserDetails caller,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.update(id, caller.getId(), request);
    }

    @Operation(summary = "Like a review")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping("/api/reviews/{id}/likes")
    public LikeResponse like(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails caller) {
        return reviewService.like(id, caller.getId());
    }

    @Operation(summary = "Remove your like from a review")
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/api/reviews/{id}/likes")
    public LikeResponse unlike(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails caller) {
        return reviewService.unlike(id, caller.getId());
    }
}
