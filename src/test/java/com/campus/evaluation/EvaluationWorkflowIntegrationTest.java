package com.campus.evaluation;

import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BaseScore;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.entity.DeductionRecord;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.entity.Major;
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
import com.campus.evaluation.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EvaluationWorkflowIntegrationTest {

    private static final String DEMO_PASSWORD = "Password@123";

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private MajorRepository majorRepository;
    @Autowired
    private SchoolClassRepository schoolClassRepository;
    @Autowired
    private EvaluationCategoryRepository categoryRepository;
    @Autowired
    private BonusApplicationRepository applicationRepository;
    @Autowired
    private BaseScoreRepository baseScoreRepository;
    @Autowired
    private DeductionRecordRepository deductionRecordRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private SchoolClass classOne;
    private SchoolClass classTwo;
    private User admin;
    private User advisorOne;
    private User advisorTwo;
    private User repOne;
    private User repTwo;
    private User studentOne;
    private User studentTwo;
    private User studentThree;
    private EvaluationCategory bonusCategory;
    private EvaluationCategory deductionCategory;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        Major major = majorRepository.save(new Major("CS", "Computer Science"));
        classOne = schoolClassRepository.save(new SchoolClass("CS-1", "Computer Science Class 1", major));
        classTwo = schoolClassRepository.save(new SchoolClass("CS-2", "Computer Science Class 2", major));

        admin = createUser("admin", "System Administrator", Role.ADMIN, null, Set.of(), null);
        advisorOne = createUser("advisor1", "Dr. Advisor One", Role.ADVISOR, null, Set.of(classOne), null);
        advisorTwo = createUser("advisor2", "Dr. Advisor Two", Role.ADVISOR, null, Set.of(classTwo), null);
        repOne = createUser("rep1", "Rep One", Role.CLASS_REP, classOne, Set.of(), "REP-001");
        repTwo = createUser("rep2", "Rep Two", Role.CLASS_REP, classTwo, Set.of(), "REP-002");
        studentOne = createUser("student1", "Student One", Role.STUDENT, classOne, Set.of(), "2026001");
        studentTwo = createUser("student2", "Student Two", Role.STUDENT, classOne, Set.of(), "2026002");
        studentThree = createUser("student3", "Student Three", Role.STUDENT, classOne, Set.of(), "2026003");

        bonusCategory = categoryRepository.save(category("Competition Awards", CategoryType.BONUS, "5.00", "10.00"));
        deductionCategory = categoryRepository.save(category("Disciplinary Deductions", CategoryType.DEDUCTION, "5.00", "5.00"));
    }

    @Test
    void loginReturnsTokenAndRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value("admin"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"WrongPassword\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void scoreIsBasePlusApprovedBonusMinusDeductions() throws Exception {
        saveBaseScore(studentOne, "80.00");
        saveBaseScore(studentTwo, "70.00");
        saveDeduction(studentOne, "2.00");
        saveApplication(studentOne, ApplicationStatus.APPROVED, "5.00", "5.00");

        mockMvc.perform(get("/api/scores/my").header("Authorization", bearer(studentOne)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseScore").value(80.00))
                .andExpect(jsonPath("$.approvedBonusTotal").value(5.00))
                .andExpect(jsonPath("$.deductionTotal").value(2.00))
                .andExpect(jsonPath("$.totalScore").value(83.00))
                .andExpect(jsonPath("$.classRank").value(1));
    }

    @Test
    void rankingUsesCompetitionRanksForEqualTotals() throws Exception {
        saveBaseScore(studentOne, "80.00");
        saveBaseScore(studentTwo, "80.00");
        saveBaseScore(studentThree, "70.00");

        mockMvc.perform(get("/api/rankings/class/{id}", classOne.getId())
                        .header("Authorization", bearer(advisorOne)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].totalScore").value(80.00))
                .andExpect(jsonPath("$[1].rank").value(1))
                .andExpect(jsonPath("$[1].totalScore").value(80.00))
                .andExpect(jsonPath("$[2].rank").value(3))
                .andExpect(jsonPath("$[2].totalScore").value(70.00));
    }

    @Test
    void roleScopeIsEnforcedOnScoresAndAdministration() throws Exception {
        saveBaseScore(studentOne, "80.00");
        saveBaseScore(studentTwo, "75.00");

        mockMvc.perform(get("/api/rankings/class/{id}", classOne.getId())
                        .header("Authorization", bearer(studentOne)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rankings/class/{id}", classOne.getId())
                        .header("Authorization", bearer(advisorTwo)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/scores/student/{id}", studentTwo.getId())
                        .header("Authorization", bearer(studentOne)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", bearer(studentOne)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
    }

    @Test
    void firstAndSecondTierReviewWorkflowWithEdgeCases() throws Exception {
        BonusApplication application = saveApplication(studentOne, ApplicationStatus.PENDING_FIRST, "6.00", null);

        // A different class representative cannot review this class.
        mockMvc.perform(post("/api/reviews/{id}/first", application.getId())
                        .header("Authorization", bearer(repTwo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"outside scope\"}"))
                .andExpect(status().isForbidden());

        // Rejection requires a comment.
        mockMvc.perform(post("/api/reviews/{id}/first", application.getId())
                        .header("Authorization", bearer(repOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"comment\":\"\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/reviews/{id}/first", application.getId())
                        .header("Authorization", bearer(repOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"Verified the supporting document.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_SECOND"));

        // An advisor for another class cannot review.
        mockMvc.perform(post("/api/reviews/{id}/second", application.getId())
                        .header("Authorization", bearer(advisorTwo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"outside scope\",\"finalPoints\":6.00}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/reviews/{id}/second", application.getId())
                        .header("Authorization", bearer(advisorOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"Confirmed final points.\",\"finalPoints\":7.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.finalPoints").value(7.50));

        // The same application cannot be decided again.
        mockMvc.perform(post("/api/reviews/{id}/second", application.getId())
                        .header("Authorization", bearer(advisorOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"comment\":\"duplicate\",\"finalPoints\":7.50}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/scores/my").header("Authorization", bearer(studentOne)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedBonusTotal").value(7.50));
    }

    @Test
    void advisorBatchApprovalUsesRequestedPoints() throws Exception {
        BonusApplication first = saveApplication(studentOne, ApplicationStatus.PENDING_SECOND, "4.00", null);
        BonusApplication second = saveApplication(studentTwo, ApplicationStatus.PENDING_SECOND, "6.00", null);
        String body = """
                {"applicationIds":[%d,%d],"decision":"APPROVE","comment":"Batch verified"}
                """.formatted(first.getId(), second.getId());

        mockMvc.perform(post("/api/reviews/batch/second")
                        .header("Authorization", bearer(advisorOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(2));

        BonusApplication savedFirst = applicationRepository.findById(first.getId()).orElseThrow();
        BonusApplication savedSecond = applicationRepository.findById(second.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPROVED, savedFirst.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPROVED, savedSecond.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(0, savedFirst.getFinalPoints().compareTo(new BigDecimal("4.00")));
        org.junit.jupiter.api.Assertions.assertEquals(0, savedSecond.getFinalPoints().compareTo(new BigDecimal("6.00")));
    }

    @Test
    void attachmentContentMustMatchItsExtension() throws Exception {
        MockMultipartFile fakePng = new MockMultipartFile("attachments", "proof.png", "image/png",
                "this is not an image".getBytes());

        mockMvc.perform(multipart("/api/applications")
                        .file(fakePng)
                        .param("categoryId", bonusCategory.getId().toString())
                        .param("title", "Spoofed attachment")
                        .param("description", "This file is not a real PNG.")
                        .param("requestedPoints", "3.00")
                        .header("Authorization", bearer(studentOne)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanUpdateBaseScoreForAssignedClass() throws Exception {
        mockMvc.perform(put("/api/scores/base/{id}", studentOne.getId())
                        .header("Authorization", bearer(advisorOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":91.25}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseScore").value(91.25))
                .andExpect(jsonPath("$.totalScore").value(91.25));

        // An advisor cannot change a student outside the assigned class.
        mockMvc.perform(put("/api/scores/base/{id}", studentOne.getId())
                        .header("Authorization", bearer(advisorTwo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":50.00}"))
                .andExpect(status().isForbidden());
    }

    private User createUser(String username, String fullName, Role role, SchoolClass schoolClass,
                            Set<SchoolClass> advisedClasses, String studentNo) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
        user.setFullName(fullName);
        user.setEmail(username + "@test.edu");
        user.setStudentNo(studentNo);
        user.setRole(role);
        user.setEnabled(true);
        user.setClassGroup(schoolClass);
        user.setAdvisedClasses(new HashSet<>(advisedClasses));
        return userRepository.saveAndFlush(user);
    }

    private EvaluationCategory category(String name, CategoryType type, String defaultPoints, String maxPoints) {
        EvaluationCategory category = new EvaluationCategory();
        category.setName(name);
        category.setType(type);
        category.setDefaultPoints(new BigDecimal(defaultPoints));
        category.setMaxPoints(new BigDecimal(maxPoints));
        category.setActive(true);
        category.setSortOrder(1);
        return category;
    }

    private void saveBaseScore(User student, String score) {
        BaseScore baseScore = new BaseScore();
        baseScore.setStudent(student);
        baseScore.setScore(new BigDecimal(score));
        baseScore.setUpdatedBy(advisorOne);
        baseScoreRepository.saveAndFlush(baseScore);
    }

    private void saveDeduction(User student, String points) {
        DeductionRecord record = new DeductionRecord();
        record.setStudent(student);
        record.setCategory(deductionCategory);
        record.setPoints(new BigDecimal(points));
        record.setReason("Test deduction");
        record.setRecordedBy(advisorOne);
        deductionRecordRepository.saveAndFlush(record);
    }

    private BonusApplication saveApplication(User student, ApplicationStatus status, String requestedPoints,
                                             String finalPoints) {
        BonusApplication application = new BonusApplication();
        application.setStudent(student);
        application.setCategory(bonusCategory);
        application.setTitle("Test application " + System.nanoTime());
        application.setDescription("Application created by an integration test.");
        application.setRequestedPoints(new BigDecimal(requestedPoints));
        application.setFinalPoints(finalPoints == null ? null : new BigDecimal(finalPoints));
        application.setStatus(status);
        application.setSubmittedAt(LocalDateTime.now());
        return applicationRepository.saveAndFlush(application);
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getUsername(), user.getRole().name());
    }
}
