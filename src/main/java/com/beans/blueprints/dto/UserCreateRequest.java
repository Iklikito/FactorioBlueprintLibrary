package com.beans.blueprints.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "[^:]*", message = "must not contain ':'") String username,
        @NotBlank @Email @Size(max = 254) String email,
        // BCrypt only uses the first 72 bytes, hence the upper bound
        @NotBlank @Size(min = 8, max = 72) String password) {
}
