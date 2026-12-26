package com.beans.blueprints.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "{validation.notBlank}")
        @Size(min = 3, max = 30, message = "{validation.size.range}")
        @Pattern(regexp = "[^:]*", message = "{validation.username.colon}")
        String username,
        @NotBlank(message = "{validation.notBlank}")
        @Email(message = "{validation.email}")
        @Size(max = 254, message = "{validation.size.max}")
        String email,
        // BCrypt only uses the first 72 bytes, hence the upper bound
        @NotBlank(message = "{validation.notBlank}")
        @Size(min = 8, max = 72, message = "{validation.size.range}")
        String password) {
}
