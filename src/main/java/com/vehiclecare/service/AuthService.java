package com.vehiclecare.service;

import com.vehiclecare.dto.AuthResponse;
import com.vehiclecare.dto.LoginRequest;
import com.vehiclecare.dto.RegisterRequest;
import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.User;
import com.vehiclecare.exception.ConflictException;
import com.vehiclecare.exception.UnauthorizedException;
import com.vehiclecare.mapper.UserMapper;
import com.vehiclecare.repository.UserRepository;
import com.vehiclecare.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private static final String[] AVATAR_COLORS = {
            "from-royal-500 to-electric-500",
            "from-violet2-500 to-royal-500",
            "from-electric-500 to-cyan-glow",
            "from-warning-500 to-danger-500",
            "from-emerald-500 to-royal-500"
    };

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActivityService activityService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       ActivityService activityService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.activityService = activityService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(request.phone().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setCreatedAt(Instant.now());
        user.setAddress("");
        user.setAvatarColor(avatarColorFor(email));

        User saved = userRepository.save(user);
        activityService.log(saved, "Account created successfully. Welcome to Vehicle Care.", "success");
        return new AuthResponse(jwtService.generateToken(saved), UserMapper.toResponse(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        return new AuthResponse(jwtService.generateToken(user), UserMapper.toResponse(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String avatarColorFor(String email) {
        return AVATAR_COLORS[Math.floorMod(email.hashCode(), AVATAR_COLORS.length)];
    }
}
