package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Used for both create (POST) and edit (PUT). Messages are keys from messages*.properties. */
public record PostRequest(
        @NotBlank(message = "{validation.notBlank}")
        @Size(max = 100, message = "{validation.size.max}")
        String title,
        @NotNull(message = "{validation.notNull}") Category category,
        // Real blueprint strings: version byte '0' followed by base64 of a zlib-compressed JSON
        @NotBlank(message = "{validation.notBlank}")
        @Size(max = 2_000_000, message = "{validation.size.max}")
        @Pattern(regexp = "^0[A-Za-z0-9+/=]+$", message = "{validation.blueprint.format}")
        String blueprintString) {
}
