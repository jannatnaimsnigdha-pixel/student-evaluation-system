package com.campus.evaluation.service;

import com.campus.evaluation.dto.AuthResponse;
import com.campus.evaluation.dto.ChangePasswordRequest;
import com.campus.evaluation.dto.LoginRequest;
import com.campus.evaluation.dto.UserDto;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.UserRepository;
import com.campus.evaluation.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final CurrentUserService currentUserService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       UserMapper userMapper, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username().trim()).orElse(null);
        if (user == null || !user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        Instant expiresAt = jwtService.getExpiration(token);
        return new AuthResponse(token, expiresAt, userMapper.toDto(user));
    }

    @Transactional(readOnly = true)
    public UserDto getProfile() {
        return userMapper.toDto(currentUserService.requireCurrentUser());
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUserService.requireCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The new password must be different from the current password.");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }
}
