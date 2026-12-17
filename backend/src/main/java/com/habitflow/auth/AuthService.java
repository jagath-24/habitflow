package com.habitflow.auth;

import com.habitflow.api.ApiDtos;
import com.habitflow.common.DomainExceptions;
import com.habitflow.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public ApiDtos.AuthResponse register(ApiDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DomainExceptions.Conflict("An account with that email already exists");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public ApiDtos.AuthResponse login(ApiDtos.LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(DomainExceptions.InvalidCredentials::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new DomainExceptions.InvalidCredentials();
        }
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public ApiDtos.UserResponse currentUser(Long userId) {
        return userRepository.findById(userId).map(this::toUserResponse)
                .orElseThrow(() -> new DomainExceptions.NotFound("User not found"));
    }

    private ApiDtos.AuthResponse toAuthResponse(User user) {
        return new ApiDtos.AuthResponse(jwtService.createToken(user.getId(), user.getEmail()), toUserResponse(user));
    }

    private ApiDtos.UserResponse toUserResponse(User user) {
        return new ApiDtos.UserResponse(user.getId(), user.getName(), user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
