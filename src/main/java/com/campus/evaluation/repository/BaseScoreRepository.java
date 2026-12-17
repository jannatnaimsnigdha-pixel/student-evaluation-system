package com.campus.evaluation.repository;

import com.campus.evaluation.entity.BaseScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BaseScoreRepository extends JpaRepository<BaseScore, Long> {

    Optional<BaseScore> findByStudentId(Long studentId);

    List<BaseScore> findByStudentIdIn(Collection<Long> studentIds);

    boolean existsByStudentId(Long studentId);
}
