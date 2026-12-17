package com.campus.evaluation.repository;

import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major", "advisedClasses", "advisedClasses.major"})
    Optional<User> findByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    boolean existsByUsername(String username);

    boolean existsByStudentNo(String studentNo);

    boolean existsByStudentNoAndIdNot(String studentNo, Long id);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major", "advisedClasses", "advisedClasses.major"})
    List<User> findAllByOrderByRoleAscFullNameAsc();

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major", "advisedClasses", "advisedClasses.major"})
    List<User> findByRole(Role role);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndEnabledTrue(Role role);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroupId(Role role, Long classId);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroupIdIn(Role role, Collection<Long> classIds);

    long countByRoleAndClassGroupId(Role role, Long classId);

    long countByRoleAndClassGroupIdAndEnabledTrue(Role role, Long classId);

    long countByClassGroupId(Long classId);

    boolean existsByAdvisedClasses_Id(Long classId);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroupIdAndEnabledTrue(Role role, Long classId);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroupIdAndEnabledTrueOrderByStudentNoAsc(Role role, Long classId);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroupIdInAndEnabledTrueOrderByClassGroupNameAscStudentNoAsc(
            Role role, Collection<Long> classIds);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndClassGroup_Major_IdAndEnabledTrueOrderByStudentNoAsc(Role role, Long majorId);

    @EntityGraph(attributePaths = {"classGroup", "classGroup.major"})
    List<User> findByRoleAndEnabledTrueOrderByStudentNoAsc(Role role);
}
