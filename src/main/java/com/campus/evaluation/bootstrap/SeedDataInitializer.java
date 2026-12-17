package com.campus.evaluation.bootstrap;

import com.campus.evaluation.entity.ApplicationAttachment;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BaseScore;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.entity.DeductionRecord;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.entity.Major;
import com.campus.evaluation.entity.ReviewAction;
import com.campus.evaluation.entity.ReviewHistory;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.repository.BaseScoreRepository;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.DeductionRecordRepository;
import com.campus.evaluation.repository.EvaluationCategoryRepository;
import com.campus.evaluation.repository.MajorRepository;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import com.campus.evaluation.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SeedDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataInitializer.class);
    private static final String DEMO_PASSWORD = "Password@123";

    private final UserRepository userRepository;
    private final MajorRepository majorRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final BaseScoreRepository baseScoreRepository;
    private final DeductionRecordRepository deductionRecordRepository;
    private final BonusApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    private Map<Long, User> classRepresentatives = Map.of();
    private Map<Long, User> classAdvisors = Map.of();
    private byte[] sampleDocument;

    public SeedDataInitializer(UserRepository userRepository, MajorRepository majorRepository,
                               SchoolClassRepository schoolClassRepository,
                               EvaluationCategoryRepository categoryRepository,
                               BaseScoreRepository baseScoreRepository,
                               DeductionRecordRepository deductionRecordRepository,
                               BonusApplicationRepository applicationRepository,
                               FileStorageService fileStorageService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.majorRepository = majorRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.categoryRepository = categoryRepository;
        this.baseScoreRepository = baseScoreRepository;
        this.deductionRecordRepository = deductionRecordRepository;
        this.applicationRepository = applicationRepository;
        this.fileStorageService = fileStorageService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        try {
            ClassPathResource document = new ClassPathResource("seed/supporting-document.png");
            if (!document.exists()) {
                throw new IllegalStateException("Sample attachment is missing from resources");
            }
            sampleDocument = document.getInputStream().readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the sample attachment", ex);
        }

        Major computerScience = majorRepository.saveAndFlush(new Major("CS", "Computer Science"));
        Major businessAdministration = majorRepository.saveAndFlush(new Major("BA", "Business Administration"));

        SchoolClass csOne = schoolClassRepository.saveAndFlush(
                new SchoolClass("CS-2023-1", "CS 2023 Class 1", computerScience));
        SchoolClass csTwo = schoolClassRepository.saveAndFlush(
                new SchoolClass("CS-2023-2", "CS 2023 Class 2", computerScience));
        SchoolClass baOne = schoolClassRepository.saveAndFlush(
                new SchoolClass("BA-2023-1", "BA 2023 Class 1", businessAdministration));

        String passwordHash = passwordEncoder.encode(DEMO_PASSWORD);
        User admin = createUser("admin", passwordHash, "System Administrator", "admin@campus.edu",
                null, Role.ADMIN, null, Set.of());

        User advisorOne = createUser("advisor1", passwordHash, "Dr. Alice Chen", "advisor1@campus.edu",
                null, Role.ADVISOR, null, Set.of(csOne, csTwo));
        User advisorTwo = createUser("advisor2", passwordHash, "Prof. Daniel Reed", "advisor2@campus.edu",
                null, Role.ADVISOR, null, Set.of(baOne));

        User representativeOne = createUser("rep1", passwordHash, "Liam Patel", "rep1@campus.edu",
                "REP-CS-01", Role.CLASS_REP, csOne, Set.of());
        User representativeTwo = createUser("rep2", passwordHash, "Sofia Ramirez", "rep2@campus.edu",
                "REP-CS-02", Role.CLASS_REP, csTwo, Set.of());
        User representativeThree = createUser("rep3", passwordHash, "Noah Johnson", "rep3@campus.edu",
                "REP-BA-01", Role.CLASS_REP, baOne, Set.of());

        classRepresentatives = Map.of(csOne.getId(), representativeOne, csTwo.getId(), representativeTwo,
                baOne.getId(), representativeThree);
        classAdvisors = Map.of(csOne.getId(), advisorOne, csTwo.getId(), advisorOne, baOne.getId(), advisorTwo);

        List<User> students = new ArrayList<>();
        students.add(createUser("student1", passwordHash, "Emily Zhang", "student1@campus.edu",
                "2023001", Role.STUDENT, csOne, Set.of()));
        students.add(createUser("student2", passwordHash, "Michael Brown", "student2@campus.edu",
                "2023002", Role.STUDENT, csOne, Set.of()));
        students.add(createUser("student3", passwordHash, "Aisha Khan", "student3@campus.edu",
                "2023003", Role.STUDENT, csOne, Set.of()));
        students.add(createUser("student4", passwordHash, "Lucas Silva", "student4@campus.edu",
                "2023004", Role.STUDENT, csOne, Set.of()));
        students.add(createUser("student5", passwordHash, "Mia Wilson", "student5@campus.edu",
                "2023005", Role.STUDENT, csTwo, Set.of()));
        students.add(createUser("student6", passwordHash, "Ethan Davis", "student6@campus.edu",
                "2023006", Role.STUDENT, csTwo, Set.of()));
        students.add(createUser("student7", passwordHash, "Priya Nair", "student7@campus.edu",
                "2023007", Role.STUDENT, csTwo, Set.of()));
        students.add(createUser("student8", passwordHash, "Omar Hassan", "student8@campus.edu",
                "2023008", Role.STUDENT, csTwo, Set.of()));
        students.add(createUser("student9", passwordHash, "Chloe Martin", "student9@campus.edu",
                "2023009", Role.STUDENT, baOne, Set.of()));
        students.add(createUser("student10", passwordHash, "Ryan Lee", "student10@campus.edu",
                "2023010", Role.STUDENT, baOne, Set.of()));
        students.add(createUser("student11", passwordHash, "Fatima Ali", "student11@campus.edu",
                "2023011", Role.STUDENT, baOne, Set.of()));
        students.add(createUser("student12", passwordHash, "Daniel Kim", "student12@campus.edu",
                "2023012", Role.STUDENT, baOne, Set.of()));

        Map<String, User> byUsername = new LinkedHashMap<>();
        byUsername.put(admin.getUsername(), admin);
        byUsername.put(advisorOne.getUsername(), advisorOne);
        byUsername.put(advisorTwo.getUsername(), advisorTwo);
        byUsername.put(representativeOne.getUsername(), representativeOne);
        byUsername.put(representativeTwo.getUsername(), representativeTwo);
        byUsername.put(representativeThree.getUsername(), representativeThree);
        students.forEach(student -> byUsername.put(student.getUsername(), student));

        List<EvaluationCategory> categories = categoryRepository.saveAllAndFlush(List.of(
                category("Civic & Ethical Conduct", CategoryType.BONUS, "3.00", "10.00", 1,
                        "Civic participation, community engagement and ethical conduct activities."),
                category("Cultural & Sports Activities", CategoryType.BONUS, "3.00", "10.00", 2,
                        "Cultural performances, sports competitions and related activities."),
                category("Volunteer Service", CategoryType.BONUS, "4.00", "10.00", 3,
                        "Verified volunteer and community service hours."),
                category("Competition Awards", CategoryType.BONUS, "5.00", "20.00", 4,
                        "Academic, innovation and skills competitions at any recognised level."),
                category("Research & Innovation", CategoryType.BONUS, "5.00", "15.00", 5,
                        "Research projects, patents and innovation outputs."),
                category("Disciplinary Deductions", CategoryType.DEDUCTION, "5.00", "20.00", 6,
                        "Recorded disciplinary deductions that reduce the total score.")
        ));
        EvaluationCategory civic = categories.get(0);
        EvaluationCategory cultural = categories.get(1);
        EvaluationCategory volunteer = categories.get(2);
        EvaluationCategory competition = categories.get(3);
        EvaluationCategory research = categories.get(4);
        EvaluationCategory disciplinary = categories.get(5);

        Map<String, String> scores = Map.ofEntries(
                Map.entry("student1", "88.50"), Map.entry("student2", "84.00"),
                Map.entry("student3", "91.00"), Map.entry("student4", "79.50"),
                Map.entry("student5", "86.00"), Map.entry("student6", "82.50"),
                Map.entry("student7", "90.00"), Map.entry("student8", "77.00"),
                Map.entry("student9", "89.00"), Map.entry("student10", "83.50"),
                Map.entry("student11", "92.50"), Map.entry("student12", "80.00")
        );
        for (Map.Entry<String, String> entry : scores.entrySet()) {
            User student = byUsername.get(entry.getKey());
            BaseScore baseScore = new BaseScore();
            baseScore.setStudent(student);
            baseScore.setScore(new BigDecimal(entry.getValue()));
            baseScore.setUpdatedBy(classAdvisors.get(student.getClassGroup().getId()));
            baseScoreRepository.save(baseScore);
        }

        seedDeduction(byUsername.get("student3"), disciplinary, "2.50", "Late return to the dormitory after curfew.");
        seedDeduction(byUsername.get("student5"), disciplinary, "1.50", "Late submission of the conduct activity form.");
        seedDeduction(byUsername.get("student7"), disciplinary, "5.00", "Absence from a required class meeting.");
        seedDeduction(byUsername.get("student12"), disciplinary, "3.00", "Violation of laboratory safety rules.");

        LocalDateTime now = LocalDateTime.now();
        List<BonusApplication> applications = new ArrayList<>();
        applications.add(seedApplication(byUsername.get("student1"), competition, "Regional Programming Contest",
                "Team placed second in the regional programming contest; award certificate attached.",
                "8.00", null, 1, 1, "Documents verified.", "Approved at the requested points.", now.minusDays(8)));
        applications.add(seedApplication(byUsername.get("student1"), volunteer, "Volunteer Tutoring Program",
                "Tutored first-year students for 20 hours during the semester.",
                "4.00", null, 1, 0, "Verified the tutoring log.", null, now.minusDays(3)));
        applications.add(seedApplication(byUsername.get("student2"), civic, "Civic Engagement Workshop",
                "Attended the campus civic engagement workshop and completed the reflection report.",
                "3.00", null, 1, 1, "Verified attendance.", "Approved.", now.minusDays(7)));
        applications.add(seedApplication(byUsername.get("student2"), cultural, "Basketball Team Captain",
                "Served as captain of the class basketball team in the inter-class tournament.",
                "5.00", null, 0, 0, null, null, now.minusDays(1)));
        applications.add(seedApplication(byUsername.get("student3"), volunteer, "Community Clean-up",
                "Participated in the community park clean-up activity.",
                "4.00", null, 3, 0, "Please attach a certificate that shows the service hours.",
                null, now.minusDays(4)));
        applications.add(seedApplication(byUsername.get("student4"), civic, "Civic Debate Club",
                "Participated in the campus civic debate club for one semester.",
                "3.00", null, 1, 1, "Membership confirmed.", "Approved.", now.minusDays(8)));
        applications.add(seedApplication(byUsername.get("student5"), competition, "Hackathon Winner",
                "Won first place in the campus hackathon with a campus sustainability project.",
                "10.00", null, 1, 1, "Award certificate verified.", "Approved at the requested points.",
                now.minusDays(9)));
        applications.add(seedApplication(byUsername.get("student6"), volunteer, "Volunteer Reading Program",
                "Volunteered at the community reading programme for primary school children.",
                "4.00", null, 1, 0, "Verified the attendance record.", null, now.minusDays(2)));
        applications.add(seedApplication(byUsername.get("student7"), competition, "National Innovation Award",
                "Claimed a national innovation award for a solo engineering project.",
                "12.00", null, 1, 2, "Documents look complete.",
                "Supporting document does not match the claimed award.", now.minusDays(5)));
        applications.add(seedApplication(byUsername.get("student8"), civic, "Charity Run",
                "Joined the campus charity run and helped with registration.",
                "4.00", null, 1, 3, "Verified participation.", "Please clarify the event date and organizer.",
                now.minusDays(4)));
        applications.add(seedApplication(byUsername.get("student9"), civic, "Model United Nations",
                "Represented the class in the campus Model United Nations conference.",
                "5.00", "4.00", 1, 1, "Conference participation confirmed.",
                "Approved at 4 points after reviewing the scope of participation.", now.minusDays(8)));
        applications.add(seedApplication(byUsername.get("student10"), competition, "Startup Pitch Competition",
                "Presented a campus recycling startup idea in the final round of the pitch competition.",
                "8.00", null, 0, 0, null, null, now.minusDays(1)));
        applications.add(seedApplication(byUsername.get("student11"), volunteer, "Volunteer Business Clinic",
                "Helped small local businesses with bookkeeping during the weekend clinic.",
                "4.00", null, 1, 1, "Verified supervision letter.", "Approved.", now.minusDays(6)));
        applications.add(seedApplication(byUsername.get("student12"), cultural, "Sports Day Organizer",
                "Helped organize the annual sports day.",
                "4.00", null, 2, 0, "Application form is incomplete.", null, now.minusDays(3)));
        applications.add(seedApplication(byUsername.get("student5"), research, "AI Research Assistant",
                "Worked as a student research assistant on a machine learning project.",
                "6.00", null, 1, 0, "Supervisor letter verified.", null, now.minusDays(2)));
        applications.add(seedApplication(byUsername.get("student9"), research, "Market Research Project",
                "Completed a market research project for a local enterprise.",
                "6.00", null, 1, 0, "Project report verified.", null, now.minusDays(2)));
        applicationRepository.saveAllAndFlush(applications);

        log.info("Seeded demo data. Sample accounts: admin, advisor1, advisor2, rep1, rep2, rep3, student1..student12");
        log.info("All demo accounts use password: {}", DEMO_PASSWORD);
    }

    private User createUser(String username, String passwordHash, String fullName, String email,
                            String studentNo, Role role, SchoolClass schoolClass, Set<SchoolClass> advisedClasses) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordHash);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setStudentNo(studentNo);
        user.setRole(role);
        user.setEnabled(true);
        user.setClassGroup(schoolClass);
        user.setAdvisedClasses(new HashSet<>(advisedClasses));
        return userRepository.saveAndFlush(user);
    }

    private EvaluationCategory category(String name, CategoryType type, String defaultPoints, String maxPoints,
                                        int sortOrder, String description) {
        EvaluationCategory category = new EvaluationCategory();
        category.setName(name);
        category.setType(type);
        category.setDefaultPoints(new BigDecimal(defaultPoints));
        category.setMaxPoints(new BigDecimal(maxPoints));
        category.setActive(true);
        category.setSortOrder(sortOrder);
        category.setDescription(description);
        return category;
    }

    private void seedDeduction(User student, EvaluationCategory category, String points, String reason) {
        DeductionRecord record = new DeductionRecord();
        record.setStudent(student);
        record.setCategory(category);
        record.setPoints(new BigDecimal(points));
        record.setReason(reason);
        record.setRecordedBy(classAdvisors.get(student.getClassGroup().getId()));
        deductionRecordRepository.save(record);
    }

    private BonusApplication seedApplication(User student, EvaluationCategory category, String title,
                                             String description, String requestedPoints, String finalPoints,
                                             int firstAction, int secondAction, String firstComment,
                                             String secondComment, LocalDateTime submittedAt) {
        BonusApplication application = new BonusApplication();
        application.setStudent(student);
        application.setCategory(category);
        application.setTitle(title);
        application.setDescription(description);
        application.setRequestedPoints(new BigDecimal(requestedPoints));
        application.setSubmittedAt(submittedAt);
        ApplicationStatus status;
        if (secondAction != 0) {
            status = switch (secondAction) {
                case 1 -> ApplicationStatus.APPROVED;
                case 2 -> ApplicationStatus.REJECTED;
                default -> ApplicationStatus.RETURNED;
            };
        } else if (firstAction == 1) {
            status = ApplicationStatus.PENDING_SECOND;
        } else if (firstAction == 2) {
            status = ApplicationStatus.REJECTED;
        } else if (firstAction == 3) {
            status = ApplicationStatus.RETURNED;
        } else {
            status = ApplicationStatus.PENDING_FIRST;
        }
        application.setStatus(status);
        if (status == ApplicationStatus.APPROVED) {
            application.setFinalPoints(finalPoints == null
                    ? application.getRequestedPoints() : new BigDecimal(finalPoints));
        }

        LocalDateTime firstTime = firstAction > 0 ? submittedAt.plusHours(20) : null;
        LocalDateTime secondTime = secondAction > 0 ? submittedAt.plusDays(2) : null;
        if (firstAction > 0) {
            application.setFirstReviewer(classRepresentatives.get(student.getClassGroup().getId()));
            application.setFirstReviewedAt(firstTime);
            application.setFirstComment(firstComment);
        }
        if (secondAction > 0) {
            application.setSecondReviewer(classAdvisors.get(student.getClassGroup().getId()));
            application.setSecondReviewedAt(secondTime);
            application.setSecondComment(secondComment);
        }

        application.addHistory(new ReviewHistory(ReviewAction.SUBMIT, student, null, submittedAt));
        if (firstAction > 0) {
            ReviewAction action = switch (firstAction) {
                case 1 -> ReviewAction.FIRST_APPROVE;
                case 2 -> ReviewAction.FIRST_REJECT;
                default -> ReviewAction.FIRST_RETURN;
            };
            application.addHistory(new ReviewHistory(action, application.getFirstReviewer(), firstComment, firstTime));
        }
        if (secondAction > 0) {
            ReviewAction action = switch (secondAction) {
                case 1 -> ReviewAction.SECOND_APPROVE;
                case 2 -> ReviewAction.SECOND_REJECT;
                default -> ReviewAction.SECOND_RETURN;
            };
            application.addHistory(new ReviewHistory(action, application.getSecondReviewer(), secondComment, secondTime));
        }
        FileStorageService.StoredFile stored = fileStorageService.storeBytes(sampleDocument,
                "supporting-document.png", "image/png");
        ApplicationAttachment attachment = new ApplicationAttachment();
        attachment.setOriginalFileName(stored.originalFileName());
        attachment.setStoredFileName(stored.storedFileName());
        attachment.setContentType(stored.contentType());
        attachment.setSizeBytes(stored.sizeBytes());
        application.addAttachment(attachment);
        return application;
    }
}
