package com.beans.blueprints.dto;

import com.beans.blueprints.entity.Category;

public record CategoryCountResponse(Category category, long postCount) {
}
