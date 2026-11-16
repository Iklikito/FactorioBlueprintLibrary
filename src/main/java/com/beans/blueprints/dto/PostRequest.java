package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Used for both create (POST) and edit (PUT). */
public record PostRequest(
        @NotBlank @Size(max = 100) String title,
        @NotNull Category category,
        // Real blueprint strings: version byte '0' followed by base64 of a zlib-compressed JSON
        @NotBlank
        @Size(max = 2_000_000)
        @Pattern(regexp = "^0[A-Za-z0-9+/=]+$", message = "must start with '0' followed by base64 characters")
        String blueprintString) {
}
