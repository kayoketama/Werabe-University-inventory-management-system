package com.werabe.inventory.api.dto.category;

public record CategoryResponse(
        int categoryId,
        String categoryName,
        String description,
        int itemCount
) {
}
