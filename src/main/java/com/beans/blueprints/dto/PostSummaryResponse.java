package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Category;
import com.beans.blueprints.entity.Post;

import java.time.Instant;

/** List-view post: no blueprint string (it can be hundreds of KB), so list pages stay small. */
public record PostSummaryResponse(
        Long id,
        String title,
        Category category,
        int likeCount,
        Instant createdAt,
        Long authorId,
        String authorUsername) {

    public static PostSummaryResponse from(Post post) {
        return new PostSummaryResponse(
                post.getId(),
                post.getTitle(),
                post.getCategory(),
                post.getLikeCount(),
                post.getCreatedAt(),
                post.getAuthor().getId(),
                post.getAuthor().getUsername());
    }
}
