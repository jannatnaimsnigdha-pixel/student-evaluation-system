package com.campus.evaluation.repository;

import com.campus.evaluation.entity.DeductionRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DeductionRecordRepository extends JpaRepository<DeductionRecord, Long> {

    @EntityGraph(attributePaths = {"category", "student", "recordedBy"})
    List<DeductionRecord> findByStudentIdOrderByRecordedAtDescIdDesc(Long studentId);

    List<DeductionRecord> findByStudentIdIn(Collection<Long> studentIds);

    boolean existsByStudentId(Long studentId);

    long countByCategoryId(Long categoryId);
}
