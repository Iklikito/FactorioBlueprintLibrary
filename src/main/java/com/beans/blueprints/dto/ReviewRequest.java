package com.beans.blueprints.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewRequest(@NotBlank @Size(max = 2000) String text) {
}
