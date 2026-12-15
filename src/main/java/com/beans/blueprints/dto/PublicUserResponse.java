package com.beans.blueprints.dto;

import com.beans.blueprints.entity.User;

/** What anyone may see about a user: no email, no password hash. */
public record PublicUserResponse(Long id, String username) {

    public static PublicUserResponse from(User user) {
        return new PublicUserResponse(user.getId(), user.getUsername());
    }
}
