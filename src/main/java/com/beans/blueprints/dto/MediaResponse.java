package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Media;

public record MediaResponse(
        Long id,
        String originalFileName,
        String contentType,
        long size,
        String url) {

    public static MediaResponse from(Media media) {
        return new MediaResponse(
                media.getId(),
                media.getOriginalFileName(),
                media.getContentType(),
                media.getSize(),
                "/api/media/" + media.getId());
    }
}
