package com.campus.evaluation.service;

import com.campus.evaluation.dto.ClassAverageDto;
import com.campus.evaluation.dto.OverviewStatsDto;
import com.campus.evaluation.dto.RankingRowDto;
import com.campus.evaluation.dto.StatusCountDto;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final BonusApplicationRepository applicationRepository;
    private final ScoreService scoreService;

    public StatsService(CurrentUserService currentUserService, UserRepository userRepository,
                        SchoolClassRepository schoolClassRepository,
                        BonusApplicationRepository applicationRepository, ScoreService scoreService) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.applicationRepository = applicationRepository;
        this.scoreService = scoreService;
    }

    @Transactional(readOnly = true)
    public OverviewStatsDto overview() {
        User actor = currentUserService.requireCurrentUser();
        return switch (actor.getRole()) {
            case ADMIN -> adminStats(actor);
            case ADVISOR -> advisorStats(actor);
            case CLASS_REP -> classRepStats(actor);
            case STUDENT -> studentStats(actor);
        };
    }

    private OverviewStatsDto adminStats(User actor) {
        List<User> students = userRepository.findByRoleAndEnabledTrueOrderByStudentNoAsc(Role.STUDENT);
        List<BonusApplication> applications = applicationRepository.findAllByOrderBySubmittedAtDescIdDesc();
        List<RankingRowDto> rankings = scoreService.rankStudents(students);
        return build(students.size(), schoolClassRepository.count(), applications, rankings, true, true);
    }

    private OverviewStatsDto advisorStats(User actor) {
        List<Long> classIds = actor.getAdvisedClasses().stream().map(SchoolClass::getId).toList();
        if (classIds.isEmpty()) {
            return build(0, 0, List.of(), List.of(), false, true);
        }
        List<User> students = userRepository
                .findByRoleAndClassGroupIdInAndEnabledTrueOrderByClassGroupNameAscStudentNoAsc(Role.STUDENT, classIds);
        List<BonusApplication> applications = applicationRepository
                .findByStudent_ClassGroup_IdInOrderBySubmittedAtDescIdDesc(classIds);
        List<RankingRowDto> rankings = scoreService.rankStudents(students);
        return build(students.size(), classIds.size(), applications, rankings, false, true);
    }

    private OverviewStatsDto classRepStats(User actor) {
        if (actor.getClassGroup() == null) {
            return build(0, 0, List.of(), List.of(), true, false);
        }
        Long classId = actor.getClassGroup().getId();
        List<User> students = userRepository
                .findByRoleAndClassGroupIdAndEnabledTrueOrderByStudentNoAsc(Role.STUDENT, classId);
        List<BonusApplication> applications = applicationRepository
                .findByStudent_ClassGroup_IdOrderBySubmittedAtDescIdDesc(classId);
        return build(students.size(), 1, applications, List.of(), true, false);
    }

    private OverviewStatsDto studentStats(User actor) {
        List<User> students = List.of(actor);
        List<BonusApplication> applications = applicationRepository
                .findByStudentIdOrderBySubmittedAtDescIdDesc(actor.getId());
        List<RankingRowDto> rankings = scoreService.rankStudents(List.of(actor));
        return build(1, actor.getClassGroup() == null ? 0 : 1, applications, rankings, true, true);
    }

    private OverviewStatsDto build(long studentCount, long classCount, List<BonusApplication> applications,
                                   List<RankingRowDto> rankings, boolean showBonusTotals, boolean showDeductions) {
        long pendingFirst = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING_FIRST).count();
        long pendingSecond = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING_SECOND).count();
        long approved = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED).count();
        long rejected = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count();
        long returned = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.RETURNED).count();

        BigDecimal approvedBonus = showBonusTotals
                ? applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED)
                .map(a -> a.getFinalPoints() == null ? BigDecimal.ZERO : a.getFinalPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                : null;

        BigDecimal deductions = null;
        if (showDeductions) {
            deductions = rankings.stream().map(RankingRowDto::deductionTotal)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        BigDecimal averageTotal = null;
        BigDecimal highestTotal = null;
        if (!rankings.isEmpty()) {
            BigDecimal sum = rankings.stream().map(RankingRowDto::totalScore).reduce(BigDecimal.ZERO, BigDecimal::add);
            averageTotal = sum.divide(BigDecimal.valueOf(rankings.size()), 2, RoundingMode.HALF_UP);
            highestTotal = rankings.stream().map(RankingRowDto::totalScore).max(Comparator.naturalOrder()).orElse(null);
        }

        List<ClassAverageDto> classAverages = new ArrayList<>();
        if (!rankings.isEmpty()) {
            Map<Long, List<RankingRowDto>> byClass = rankings.stream()
                    .filter(row -> row.classId() != null)
                    .collect(Collectors.groupingBy(RankingRowDto::classId, LinkedHashMap::new, Collectors.toList()));
            byClass.forEach((classId, rows) -> {
                BigDecimal sum = rows.stream().map(RankingRowDto::totalScore).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal average = sum.divide(BigDecimal.valueOf(rows.size()), 2, RoundingMode.HALF_UP);
                classAverages.add(new ClassAverageDto(classId, rows.get(0).className(), rows.size(), average));
            });
            classAverages.sort(Comparator.comparing(ClassAverageDto::className, Comparator.nullsLast(String::compareTo)));
        }

        List<StatusCountDto> distribution = new ArrayList<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            distribution.add(new StatusCountDto(status.name(), switch (status) {
                case PENDING_FIRST -> pendingFirst;
                case PENDING_SECOND -> pendingSecond;
                case APPROVED -> approved;
                case REJECTED -> rejected;
                case RETURNED -> returned;
            }));
        }
        return new OverviewStatsDto(
                studentCount,
                classCount,
                applications.size(),
                pendingFirst,
                pendingSecond,
                approved,
                rejected,
                returned,
                approvedBonus,
                deductions,
                averageTotal,
                highestTotal,
                distribution,
                classAverages
        );
    }
}
