package com.campus.evaluation.controller;

import com.campus.evaluation.dto.CategoryDto;
import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryDto> activeCategories(@RequestParam(required = false) CategoryType type) {
        return categoryService.listActive().stream()
                .filter(category -> type == null || category.type() == type)
                .toList();
    }
}
