package com.campus.evaluation.service;

import com.campus.evaluation.dto.CreateUserRequest;
import com.campus.evaluation.dto.UpdateUserRequest;
import com.campus.evaluation.dto.UserDto;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.BaseScoreRepository;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.DeductionRecordRepository;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final CurrentUserService currentUserService;
    private final BonusApplicationRepository bonusApplicationRepository;
    private final BaseScoreRepository baseScoreRepository;
    private final DeductionRecordRepository deductionRecordRepository;

    public UserService(UserRepository userRepository, SchoolClassRepository schoolClassRepository,
                       PasswordEncoder passwordEncoder, UserMapper userMapper,
                       CurrentUserService currentUserService, BonusApplicationRepository bonusApplicationRepository,
                       BaseScoreRepository baseScoreRepository, DeductionRecordRepository deductionRecordRepository) {
        this.userRepository = userRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.currentUserService = currentUserService;
        this.bonusApplicationRepository = bonusApplicationRepository;
        this.baseScoreRepository = baseScoreRepository;
        this.deductionRecordRepository = deductionRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<UserDto> list(Role role, String query) {
        List<User> users = userRepository.findAllByOrderByRoleAscFullNameAsc();
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return users.stream()
                .filter(user -> role == null || user.getRole() == role)
                .filter(user -> needle.isEmpty()
                        || contains(user.getUsername(), needle)
                        || contains(user.getFullName(), needle)
                        || contains(user.getStudentNo(), needle)
                        || contains(user.getEmail(), needle))
                .map(userMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserDto get(Long id) {
        return userMapper.toDto(requireUser(id));
    }

    @Transactional
    public UserDto create(CreateUserRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Username is already in use.");
        }
        String studentNo = normalize(request.studentNo());
        validateStudentNo(studentNo, null);

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmail(normalize(request.email()));
        user.setStudentNo(studentNo);
        user.setRole(request.role());
        user.setEnabled(request.enabled() == null || request.enabled());
        applyRoleAndScope(user, request.role(), request.classId(), request.advisedClassIds(), null);
        user.setStudentNo(allowedStudentNo(user.getRole(), studentNo));
        User saved = userRepository.saveAndFlush(user);
        return userMapper.toDto(saved);
    }

    @Transactional
    public UserDto update(Long id, UpdateUserRequest request) {
        User user = requireUser(id);
        User actor = currentUserService.requireCurrentUser();
        boolean enabled = request.enabled() == null || request.enabled();

        if (Objects.equals(actor.getId(), user.getId())
                && (request.role() != user.getRole() || !enabled)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "You cannot change your own role or disable your own account.");
        }

        if (user.getRole() == Role.ADMIN && (request.role() != Role.ADMIN || !enabled)) {
            long activeAdmins = userRepository.findByRoleAndEnabledTrue(Role.ADMIN).size();
            if (activeAdmins <= 1) {
                throw new BusinessException(HttpStatus.CONFLICT, "At least one active administrator is required.");
            }
        }

        if (user.getRole() == Role.STUDENT && request.role() != Role.STUDENT) {
            boolean hasEvaluationData = bonusApplicationRepository.existsByStudentId(user.getId())
                    || baseScoreRepository.existsByStudentId(user.getId())
                    || deductionRecordRepository.existsByStudentId(user.getId());
            if (hasEvaluationData) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "This student already has evaluation data; their role cannot be changed.");
            }
        }

        String studentNo = normalize(request.studentNo());
        validateStudentNo(studentNo, user.getId());

        user.setFullName(request.fullName().trim());
        user.setEmail(normalize(request.email()));
        user.setRole(request.role());
        user.setEnabled(enabled);
        applyRoleAndScope(user, request.role(), request.classId(), request.advisedClassIds(), user.getId());
        user.setStudentNo(allowedStudentNo(user.getRole(), studentNo));

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.newPassword().length() < 8 || request.newPassword().length() > 72) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Password must be between 8 and 72 characters.");
            }
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }
        return userMapper.toDto(userRepository.saveAndFlush(user));
    }

    private void applyRoleAndScope(User user, Role role, Long classId, Set<Long> advisedClassIds, Long currentUserId) {
        if (role == Role.STUDENT || role == Role.CLASS_REP) {
            if (classId == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "A class is required for this role.");
            }
            SchoolClass schoolClass = schoolClassRepository.findById(classId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "The selected class does not exist."));
            if (role == Role.CLASS_REP && user.isEnabled()) {
                List<User> currentReps = userRepository.findByRoleAndClassGroupIdAndEnabledTrue(Role.CLASS_REP, classId);
                boolean anotherRepExists = currentReps.stream()
                        .anyMatch(rep -> !Objects.equals(rep.getId(), currentUserId));
                if (anotherRepExists) {
                    throw new BusinessException(HttpStatus.CONFLICT,
                            "This class already has an active class representative.");
                }
            }
            user.setClassGroup(schoolClass);
            user.setAdvisedClasses(new HashSet<>());
        } else if (role == Role.ADVISOR) {
            if (advisedClassIds == null || advisedClassIds.isEmpty()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Advisors must be assigned at least one class.");
            }
            Set<SchoolClass> classes = new HashSet<>();
            for (Long advisedClassId : advisedClassIds) {
                classes.add(schoolClassRepository.findById(advisedClassId)
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST,
                                "One of the selected advisor classes does not exist.")));
            }
            user.setClassGroup(null);
            user.setAdvisedClasses(classes);
        } else {
            user.setClassGroup(null);
            user.setAdvisedClasses(new HashSet<>());
        }
    }

    private void validateStudentNo(String studentNo, Long currentUserId) {
        if (studentNo == null) {
            return;
        }
        boolean exists = currentUserId == null
                ? userRepository.existsByStudentNo(studentNo)
                : userRepository.existsByStudentNoAndIdNot(studentNo, currentUserId);
        if (exists) {
            throw new BusinessException(HttpStatus.CONFLICT, "Student number is already in use.");
        }
    }

    private String allowedStudentNo(Role role, String studentNo) {
        if (role == Role.STUDENT) {
            if (studentNo == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "A student number is required for students.");
            }
            return studentNo;
        }
        if (role == Role.CLASS_REP) {
            return studentNo;
        }
        return null;
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
