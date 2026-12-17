package com.campus.evaluation.repository;

import com.campus.evaluation.entity.SchoolClass;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    @EntityGraph(attributePaths = "major")
    List<SchoolClass> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "major")
    List<SchoolClass> findByMajorIdOrderByNameAsc(Long majorId);

    long countByMajorId(Long majorId);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByNameAndMajorId(String name, Long majorId);

    boolean existsByNameAndMajorIdAndIdNot(String name, Long majorId, Long id);
}
