package com.beans.blueprints.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PUT /api/profile. Leave password out (or null) to keep the current one. */
public record ProfileUpdateRequest(
        // ':' separates username and password in HTTP Basic, so it cannot be part of a username
        @NotBlank(message = "{validation.notBlank}")
        @Size(min = 3, max = 30, message = "{validation.size.range}")
        @Pattern(regexp = "[^:]*", message = "{validation.username.colon}")
        String username,
        @NotBlank(message = "{validation.notBlank}")
        @Email(message = "{validation.email}")
        @Size(max = 254, message = "{validation.size.max}")
        String email,
        @Size(min = 8, max = 72, message = "{validation.size.range}")
        @Pattern(regexp = "(?s).*\\S.*", message = "{validation.password.blank}")
        String password) {
}
