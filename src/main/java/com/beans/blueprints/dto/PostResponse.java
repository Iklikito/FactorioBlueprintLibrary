package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Category;
import com.beans.blueprints.entity.Post;

import java.time.Instant;
import java.util.List;

/** Full post (detail view): includes the blueprint string and attached media. */
public record PostResponse(
        Long id,
        String title,
        Category category,
        String blueprintString,
        int likeCount,
        Instant createdAt,
        Long authorId,
        String authorUsername,
        List<MediaResponse> media) {

    /** Must be called inside a transaction: it touches the lazy author and media. */
    public static PostResponse from(Post post) {
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getCategory(),
                post.getBlueprintString(),
                post.getLikeCount(),
                post.getCreatedAt(),
                post.getAuthor().getId(),
                post.getAuthor().getUsername(),
                post.getMedia().stream().map(MediaResponse::from).toList());
    }
}
