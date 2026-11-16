package com.beans.blueprints.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Our own stable JSON shape for pages. Serializing Spring's PageImpl directly is discouraged
 * (its JSON structure is not a guaranteed contract), so we copy just the fields clients need.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
