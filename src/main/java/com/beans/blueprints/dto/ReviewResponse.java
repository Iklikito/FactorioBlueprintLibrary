package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Review;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        String text,
        int likeCount,
        Instant createdAt,
        Long authorId,
        String authorUsername,
        Long postId) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getText(),
                review.getLikeCount(),
                review.getCreatedAt(),
                review.getAuthor().getId(),
                review.getAuthor().getUsername(),
                // getId() on a lazy proxy does not trigger a query: the id is already in the FK column
                review.getPost().getId());
    }
}
