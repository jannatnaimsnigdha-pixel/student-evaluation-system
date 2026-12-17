package com.campus.evaluation.repository;

import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.entity.EvaluationCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationCategoryRepository extends JpaRepository<EvaluationCategory, Long> {

    List<EvaluationCategory> findAllByOrderBySortOrderAscNameAsc();

    List<EvaluationCategory> findByActiveTrueOrderBySortOrderAscNameAsc();

    List<EvaluationCategory> findByTypeAndActiveTrueOrderBySortOrderAscNameAsc(CategoryType type);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
