package com.campus.evaluation.repository;

import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BonusApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BonusApplicationRepository extends JpaRepository<BonusApplication, Long> {

    @EntityGraph(attributePaths = {"student", "student.classGroup", "category"})
    List<BonusApplication> findByStudentIdOrderBySubmittedAtDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.classGroup", "category"})
    List<BonusApplication> findByStudent_ClassGroup_IdOrderBySubmittedAtDescIdDesc(Long classId);

    @EntityGraph(attributePaths = {"student", "student.classGroup", "category"})
    List<BonusApplication> findByStudent_ClassGroup_IdInOrderBySubmittedAtDescIdDesc(Collection<Long> classIds);

    @EntityGraph(attributePaths = {"student", "student.classGroup", "category"})
    List<BonusApplication> findAllByOrderBySubmittedAtDescIdDesc();

    @EntityGraph(attributePaths = {"category"})
    List<BonusApplication> findByStudentIdInAndStatus(Collection<Long> studentIds, ApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BonusApplication a where a.id = :id")
    Optional<BonusApplication> findByIdForUpdate(@Param("id") Long id);

    boolean existsByStudentIdAndCategoryIdAndTitleIgnoreCaseAndStatusIn(
            Long studentId, Long categoryId, String title, Collection<ApplicationStatus> statuses);

    boolean existsByStudentIdAndCategoryIdAndTitleIgnoreCaseAndStatusInAndIdNot(
            Long studentId, Long categoryId, String title, Collection<ApplicationStatus> statuses, Long id);

    boolean existsByStudentId(Long studentId);

    long countByCategoryId(Long categoryId);
}
