package com.campus.evaluation.service;

import com.campus.evaluation.dto.CategoryDto;
import com.campus.evaluation.dto.CategoryRequest;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.DeductionRecordRepository;
import com.campus.evaluation.repository.EvaluationCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final EvaluationCategoryRepository categoryRepository;
    private final BonusApplicationRepository bonusApplicationRepository;
    private final DeductionRecordRepository deductionRecordRepository;

    public CategoryService(EvaluationCategoryRepository categoryRepository,
                           BonusApplicationRepository bonusApplicationRepository,
                           DeductionRecordRepository deductionRecordRepository) {
        this.categoryRepository = categoryRepository;
        this.bonusApplicationRepository = bonusApplicationRepository;
        this.deductionRecordRepository = deductionRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listActive() {
        return categoryRepository.findByActiveTrueOrderBySortOrderAscNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listAll() {
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public CategoryDto create(CategoryRequest request) {
        validatePoints(request);
        String name = request.name().trim();
        if (categoryRepository.existsByName(name)) {
            throw new BusinessException(HttpStatus.CONFLICT, "A category with this name already exists.");
        }
        EvaluationCategory category = new EvaluationCategory();
        apply(category, request.name(), request);
        return toDto(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest request) {
        validatePoints(request);
        EvaluationCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Category not found."));
        String name = request.name().trim();
        if (categoryRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "A category with this name already exists.");
        }
        if (category.getType() != request.type()
                && (bonusApplicationRepository.countByCategoryId(id) > 0
                || deductionRecordRepository.countByCategoryId(id) > 0)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "The category type cannot be changed because records already reference it.");
        }
        apply(category, name, request);
        return toDto(categoryRepository.saveAndFlush(category));
    }

    private void apply(EvaluationCategory category, String name, CategoryRequest request) {
        category.setName(name);
        category.setType(request.type());
        category.setDefaultPoints(request.defaultPoints());
        category.setMaxPoints(request.maxPoints());
        category.setActive(request.active());
        category.setDescription(request.description() == null ? null : request.description().trim());
        category.setSortOrder(request.sortOrder());
    }

    private void validatePoints(CategoryRequest request) {
        if (request.defaultPoints().compareTo(request.maxPoints()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Default points cannot be greater than the maximum points.");
        }
    }

    private CategoryDto toDto(EvaluationCategory category) {
        return new CategoryDto(category.getId(), category.getName(), category.getType(),
                category.getDefaultPoints(), category.getMaxPoints(), category.isActive(),
                category.getDescription(), category.getSortOrder());
    }
}
