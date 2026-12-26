package com.beans.blueprints.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank(message = "{validation.notBlank}")
        @Size(max = 2000, message = "{validation.size.max}")
        String text) {
}
