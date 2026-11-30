package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.category.CategoryResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.dao.CategoryDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the framework-neutral category DAO. The core DAO exposes
 * only findAll(), so single-category lookups are resolved from that result.
 */
@Service
public class CategoryApiService {

    private final CategoryDAO categoryDAO;

    public CategoryApiService(CategoryDAO categoryDAO) {
        this.categoryDAO = categoryDAO;
    }

    public List<CategoryResponse> getCategories() throws SQLException {
        return ApiDtoMapper.toCategoryResponses(categoryDAO.findAll());
    }

    public CategoryResponse getCategory(int categoryId) throws SQLException {
        return categoryDAO.findAll().stream()
                .filter(category -> category.getCategoryId() == categoryId)
                .findFirst()
                .map(ApiDtoMapper::toCategoryResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
