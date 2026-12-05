package com.vehiclecare.service;

import com.vehiclecare.dto.ChangePasswordRequest;
import com.vehiclecare.dto.UpdateProfileRequest;
import com.vehiclecare.dto.UserResponse;
import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.User;
import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.ForbiddenException;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.exception.UnauthorizedException;
import com.vehiclecare.mapper.UserMapper;
import com.vehiclecare.repository.UserRepository;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAccounts() {
        SecurityUtils.requireAdmin();
        return userRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(UserMapper::toResponse).toList();
    }

    @Transactional
    public UserResponse updateProfile(UUID id, UpdateProfileRequest request) {
        SecurityUtils.requireSelfOrAdmin(id);
        User user = findUser(id);

        if (request.fullName() != null) {
            user.setFullName(ParsingUtils.requireNonBlank(request.fullName(), "Full name"));
        }
        if (request.phone() != null) {
            user.setPhone(ParsingUtils.requireNonBlank(request.phone(), "Phone number"));
        }
        if (request.address() != null) {
            user.setAddress(request.address().trim());
        }

        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse changePassword(UUID id, ChangePasswordRequest request) {
        SecurityUtils.requireSelfOrAdmin(id);
        User user = findUser(id);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new UnauthorizedException("Current password is incorrect.");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new BadRequestException("The new password must be different from the current password.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public User requireCustomer(UUID id) {
        User user = findUser(id);
        if (user.getRole() != Role.CUSTOMER) {
            throw new BadRequestException("Vehicles can only belong to customer accounts.");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User account not found."));
    }

    public void requireSelf(UUID id) {
        if (!SecurityUtils.currentUserId().equals(id)) {
            throw new ForbiddenException("You cannot modify another user's account.");
        }
    }
}
