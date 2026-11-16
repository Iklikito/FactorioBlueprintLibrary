package com.beans.blueprints.dto;

/** Result of a like/unlike call: the new total and whether the caller currently likes the item. */
public record LikeResponse(Long id, int likeCount, boolean likedByCaller) {
}
