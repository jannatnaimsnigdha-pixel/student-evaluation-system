package com.campus.evaluation.service;

import com.campus.evaluation.dto.BaseScoreRequest;
import com.campus.evaluation.dto.BonusItemDto;
import com.campus.evaluation.dto.CreateDeductionRequest;
import com.campus.evaluation.dto.DeductionDto;
import com.campus.evaluation.dto.RankingRowDto;
import com.campus.evaluation.dto.SchoolClassDto;
import com.campus.evaluation.dto.StudentScoreDetailDto;
import com.campus.evaluation.dto.StudentScoreRowDto;
import com.campus.evaluation.dto.UpdateDeductionRequest;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BaseScore;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.entity.DeductionRecord;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.BaseScoreRepository;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.DeductionRecordRepository;
import com.campus.evaluation.repository.EvaluationCategoryRepository;
import com.campus.evaluation.repository.MajorRepository;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ScoreService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final UserRepository userRepository;
    private final BonusApplicationRepository applicationRepository;
    private final BaseScoreRepository baseScoreRepository;
    private final DeductionRecordRepository deductionRecordRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final MajorRepository majorRepository;
    private final CurrentUserService currentUserService;
    private final AccessScopeService accessScopeService;

    public ScoreService(UserRepository userRepository, BonusApplicationRepository applicationRepository,
                        BaseScoreRepository baseScoreRepository, DeductionRecordRepository deductionRecordRepository,
                        EvaluationCategoryRepository categoryRepository, SchoolClassRepository schoolClassRepository,
                        MajorRepository majorRepository, CurrentUserService currentUserService,
                        AccessScopeService accessScopeService) {
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.baseScoreRepository = baseScoreRepository;
        this.deductionRecordRepository = deductionRecordRepository;
        this.categoryRepository = categoryRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.majorRepository = majorRepository;
        this.currentUserService = currentUserService;
        this.accessScopeService = accessScopeService;
    }

    @Transactional(readOnly = true)
    public List<SchoolClassDto> manageableClasses() {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.ADVISOR) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only administrators and advisors can list manageable classes.");
        }
        List<SchoolClass> classes = actor.getRole() == Role.ADMIN
                ? new ArrayList<>(schoolClassRepository.findAllByOrderByNameAsc())
                : new ArrayList<>(actor.getAdvisedClasses());
        classes.sort(Comparator.comparing(SchoolClass::getName));
        return classes.stream().map(schoolClass -> new SchoolClassDto(
                schoolClass.getId(),
                schoolClass.getCode(),
                schoolClass.getName(),
                schoolClass.getMajor().getId(),
                schoolClass.getMajor().getName(),
                userRepository.countByRoleAndClassGroupIdAndEnabledTrue(Role.STUDENT, schoolClass.getId())
        )).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentScoreRowDto> listStudentsForClass(Long classId) {
        User actor = currentUserService.requireCurrentUser();
        requireClass(classId);
        accessScopeService.assertCanManageClassScores(actor, classId);
        List<User> students = userRepository.findByRoleAndClassGroupIdAndEnabledTrueOrderByStudentNoAsc(
                Role.STUDENT, classId);
        Map<Long, Computation> computations = compute(students);
        return students.stream().map(student -> {
            Computation computation = computations.get(student.getId());
            return new StudentScoreRowDto(student.getId(), student.getStudentNo(), student.getFullName(),
                    classId, student.getClassGroup().getName(), computation.baseScore(),
                    computation.bonusTotal(), computation.deductionTotal(), computation.totalScore());
        }).toList();
    }

    @Transactional(readOnly = true)
    public StudentScoreDetailDto getStudentScore(Long studentId) {
        User actor = currentUserService.requireCurrentUser();
        User student = requireStudent(studentId);
        accessScopeService.assertCanViewScore(actor, student);
        return buildDetail(student);
    }

    @Transactional(readOnly = true)
    public StudentScoreDetailDto getMyScore() {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.STUDENT) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only a student has a personal evaluation.");
        }
        return buildDetail(actor);
    }

    @Transactional
    public StudentScoreDetailDto setBaseScore(Long studentId, BaseScoreRequest request) {
        User actor = currentUserService.requireCurrentUser();
        User student = requireStudent(studentId);
        accessScopeService.assertCanManageScores(actor, student);
        if (request.score() == null || request.score().compareTo(BigDecimal.ZERO) < 0
                || request.score().compareTo(new BigDecimal("100.00")) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Base score must be between 0 and 100.");
        }
        BaseScore baseScore = baseScoreRepository.findByStudentId(studentId).orElseGet(BaseScore::new);
        baseScore.setStudent(student);
        baseScore.setScore(scale(request.score()));
        baseScore.setUpdatedBy(actor);
        baseScoreRepository.saveAndFlush(baseScore);
        return buildDetail(student);
    }

    @Transactional
    public StudentScoreDetailDto addDeduction(CreateDeductionRequest request) {
        User actor = currentUserService.requireCurrentUser();
        User student = requireStudent(request.studentId());
        accessScopeService.assertCanManageScores(actor, student);
        EvaluationCategory category = requireDeductionCategory(request.categoryId(), null);
        validateDeductionPoints(request.points(), category);
        DeductionRecord record = new DeductionRecord();
        record.setStudent(student);
        record.setCategory(category);
        record.setPoints(scale(request.points()));
        record.setReason(request.reason().trim());
        record.setRecordedBy(actor);
        deductionRecordRepository.saveAndFlush(record);
        return buildDetail(student);
    }

    @Transactional
    public StudentScoreDetailDto updateDeduction(Long id, UpdateDeductionRequest request) {
        User actor = currentUserService.requireCurrentUser();
        DeductionRecord record = deductionRecordRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Deduction record not found."));
        User student = requireStudent(record.getStudent().getId());
        accessScopeService.assertCanManageScores(actor, student);
        EvaluationCategory category = requireDeductionCategory(request.categoryId(), record.getCategory().getId());
        validateDeductionPoints(request.points(), category);
        record.setCategory(category);
        record.setPoints(scale(request.points()));
        record.setReason(request.reason().trim());
        record.setRecordedBy(actor);
        deductionRecordRepository.saveAndFlush(record);
        return buildDetail(student);
    }

    @Transactional
    public StudentScoreDetailDto deleteDeduction(Long id) {
        User actor = currentUserService.requireCurrentUser();
        DeductionRecord record = deductionRecordRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Deduction record not found."));
        User student = requireStudent(record.getStudent().getId());
        accessScopeService.assertCanManageScores(actor, student);
        deductionRecordRepository.delete(record);
        deductionRecordRepository.flush();
        return buildDetail(student);
    }

    @Transactional(readOnly = true)
    public List<RankingRowDto> classRanking(Long classId) {
        User actor = currentUserService.requireCurrentUser();
        requireClass(classId);
        accessScopeService.assertCanViewClassRanking(actor, classId);
        List<User> students = userRepository.findByRoleAndClassGroupIdAndEnabledTrueOrderByStudentNoAsc(
                Role.STUDENT, classId);
        return rankStudents(students);
    }

    @Transactional(readOnly = true)
    public List<RankingRowDto> majorRanking(Long majorId) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.ADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only an administrator can view major rankings.");
        }
        if (!majorRepository.existsById(majorId)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Major not found.");
        }
        List<User> students = userRepository.findByRoleAndClassGroup_Major_IdAndEnabledTrueOrderByStudentNoAsc(
                Role.STUDENT, majorId);
        return rankStudents(students);
    }

    /**
     * Computes class or major rankings for an already access-checked student list.
     * Equal totals receive the same competition rank (1, 1, 3, ...).
     */
    @Transactional(readOnly = true)
    public List<RankingRowDto> rankStudents(List<User> students) {
        if (students == null || students.isEmpty()) {
            return List.of();
        }
        Map<Long, Computation> computations = compute(students);
        List<User> sorted = new ArrayList<>(students);
        sorted.sort(Comparator.comparing((User student) -> computations.get(student.getId()).totalScore())
                .reversed()
                .thenComparing(User::getStudentNo, Comparator.nullsLast(String::compareTo))
                .thenComparing(User::getId));
        List<RankingRowDto> rows = new ArrayList<>();
        BigDecimal previousTotal = null;
        int previousRank = 0;
        for (int index = 0; index < sorted.size(); index++) {
            User student = sorted.get(index);
            Computation computation = computations.get(student.getId());
            int rank = index + 1;
            if (previousTotal != null && computation.totalScore().compareTo(previousTotal) == 0) {
                rank = previousRank;
            }
            previousTotal = computation.totalScore();
            previousRank = rank;
            SchoolClass schoolClass = student.getClassGroup();
            rows.add(new RankingRowDto(
                    rank,
                    student.getId(),
                    student.getStudentNo(),
                    student.getFullName(),
                    schoolClass == null ? null : schoolClass.getId(),
                    schoolClass == null ? null : schoolClass.getName(),
                    schoolClass == null ? null : schoolClass.getMajor().getId(),
                    schoolClass == null ? null : schoolClass.getMajor().getName(),
                    computation.baseScore(),
                    computation.bonusTotal(),
                    computation.deductionTotal(),
                    computation.totalScore()
            ));
        }
        return rows;
    }

    /**
     * Used by dashboard statistics. No permission check is performed here; callers
     * must only pass students they are allowed to aggregate.
     */
    @Transactional(readOnly = true)
    public Map<Long, StudentTotals> totalsByStudent(List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return Map.of();
        }
        List<User> students = userRepository.findAllById(studentIds);
        return compute(students).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> new StudentTotals(entry.getValue().baseScore(), entry.getValue().bonusTotal(),
                                entry.getValue().deductionTotal(), entry.getValue().totalScore())));
    }

    private StudentScoreDetailDto buildDetail(User student) {
        SchoolClass schoolClass = student.getClassGroup();
        List<User> classStudents = schoolClass == null ? List.of()
                : userRepository.findByRoleAndClassGroupIdAndEnabledTrueOrderByStudentNoAsc(
                Role.STUDENT, schoolClass.getId());
        List<User> majorStudents = schoolClass == null ? List.of()
                : userRepository.findByRoleAndClassGroup_Major_IdAndEnabledTrueOrderByStudentNoAsc(
                Role.STUDENT, schoolClass.getMajor().getId());
        List<RankingRowDto> classRanking = rankStudents(classStudents);
        List<RankingRowDto> majorRanking = rankStudents(majorStudents);
        Integer classRank = classRanking.stream().filter(row -> Objects.equals(row.studentId(), student.getId()))
                .map(RankingRowDto::rank).findFirst().orElse(null);
        Integer majorRank = majorRanking.stream().filter(row -> Objects.equals(row.studentId(), student.getId()))
                .map(RankingRowDto::rank).findFirst().orElse(null);

        Map<Long, Computation> computations = compute(List.of(student));
        Computation computation = computations.get(student.getId());
        List<BonusApplication> approved = applicationRepository.findByStudentIdInAndStatus(
                List.of(student.getId()), ApplicationStatus.APPROVED);
        List<BonusItemDto> bonusItems = approved.stream()
                .map(application -> new BonusItemDto(
                        application.getId(),
                        application.getTitle(),
                        application.getCategory().getId(),
                        application.getCategory().getName(),
                        application.getRequestedPoints(),
                        application.getFinalPoints(),
                        application.getSecondReviewedAt() == null ? application.getUpdatedAt() : application.getSecondReviewedAt()))
                .toList();
        List<DeductionDto> deductionItems = deductionRecordRepository
                .findByStudentIdOrderByRecordedAtDescIdDesc(student.getId()).stream()
                .map(this::toDeductionDto).toList();
        return new StudentScoreDetailDto(
                student.getId(),
                student.getStudentNo(),
                student.getFullName(),
                schoolClass == null ? null : schoolClass.getId(),
                schoolClass == null ? null : schoolClass.getName(),
                schoolClass == null ? null : schoolClass.getMajor().getId(),
                schoolClass == null ? null : schoolClass.getMajor().getName(),
                computation.baseScore(),
                computation.bonusTotal(),
                computation.deductionTotal(),
                computation.totalScore(),
                classRank,
                majorRank,
                classRanking.size(),
                majorRanking.size(),
                bonusItems,
                deductionItems
        );
    }

    private Map<Long, Computation> compute(List<User> students) {
        if (students.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = students.stream().map(User::getId).toList();
        Map<Long, BaseScore> baseByStudent = baseScoreRepository.findByStudentIdIn(ids).stream()
                .collect(Collectors.toMap(base -> base.getStudent().getId(), Function.identity(), (a, b) -> a));
        Map<Long, BigDecimal> bonusByStudent = applicationRepository
                .findByStudentIdInAndStatus(ids, ApplicationStatus.APPROVED).stream()
                .collect(Collectors.groupingBy(application -> application.getStudent().getId(),
                        Collectors.reducing(ZERO, application -> valueOrZero(application.getFinalPoints()), BigDecimal::add)));
        Map<Long, BigDecimal> deductionByStudent = deductionRecordRepository.findByStudentIdIn(ids).stream()
                .collect(Collectors.groupingBy(record -> record.getStudent().getId(),
                        Collectors.reducing(ZERO, record -> valueOrZero(record.getPoints()), BigDecimal::add)));
        return students.stream().collect(Collectors.toMap(User::getId, student -> {
            BaseScore base = baseByStudent.get(student.getId());
            BigDecimal baseValue = base == null ? null : scale(base.getScore());
            BigDecimal bonus = scale(bonusByStudent.getOrDefault(student.getId(), ZERO));
            BigDecimal deduction = scale(deductionByStudent.getOrDefault(student.getId(), ZERO));
            BigDecimal total = scale((baseValue == null ? ZERO : baseValue).add(bonus).subtract(deduction));
            return new Computation(baseValue, bonus, deduction, total);
        }));
    }

    private User requireStudent(Long id) {
        User student = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Student not found."));
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Student not found.");
        }
        return student;
    }

    private SchoolClass requireClass(Long id) {
        return schoolClassRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Class not found."));
    }

    private EvaluationCategory requireDeductionCategory(Long categoryId, Long currentCategoryId) {
        EvaluationCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "The selected category does not exist."));
        if (category.getType() != CategoryType.DEDUCTION) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Only deduction categories can be used here.");
        }
        boolean unchanged = currentCategoryId != null && Objects.equals(currentCategoryId, category.getId());
        if (!category.isActive() && !unchanged) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The selected category is not active.");
        }
        return category;
    }

    private void validateDeductionPoints(BigDecimal points, EvaluationCategory category) {
        if (points == null || points.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Deduction points must be greater than zero.");
        }
        if (points.compareTo(category.getMaxPoints()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Deduction points cannot exceed the category maximum of " + category.getMaxPoints() + ".");
        }
    }

    private DeductionDto toDeductionDto(DeductionRecord record) {
        return new DeductionDto(
                record.getId(),
                record.getStudent().getId(),
                record.getCategory().getId(),
                record.getCategory().getName(),
                record.getPoints(),
                record.getReason(),
                record.getRecordedBy() == null ? null : record.getRecordedBy().getFullName(),
                record.getRecordedAt()
        );
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? ZERO : scale(value);
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private record Computation(BigDecimal baseScore, BigDecimal bonusTotal, BigDecimal deductionTotal,
                               BigDecimal totalScore) {
    }

    public record StudentTotals(BigDecimal baseScore, BigDecimal bonusTotal, BigDecimal deductionTotal,
                                BigDecimal totalScore) {
    }
}
