package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.category.CategoryResponse;
import com.werabe.inventory.api.service.CategoryApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryApiService categoryApiService;

    public CategoryController(CategoryApiService categoryApiService) {
        this.categoryApiService = categoryApiService;
    }

    @GetMapping
    public List<CategoryResponse> getCategories() throws SQLException {
        return categoryApiService.getCategories();
    }

    @GetMapping("/{id}")
    public CategoryResponse getCategory(@PathVariable int id) throws SQLException {
        return categoryApiService.getCategory(id);
    }
}
