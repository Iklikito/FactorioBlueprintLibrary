package com.beans.blueprints.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PUT /api/profile. Leave password out (or null) to keep the current one. */
public record ProfileUpdateRequest(
        // ':' separates username and password in HTTP Basic, so it cannot be part of a username
        @NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "[^:]*", message = "must not contain ':'") String username,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(min = 8, max = 72) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String password) {
}
