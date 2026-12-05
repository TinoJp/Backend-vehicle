package com.vehiclecare.controller;

import com.vehiclecare.dto.ChangePasswordRequest;
import com.vehiclecare.dto.UpdateProfileRequest;
import com.vehiclecare.dto.UserResponse;
import com.vehiclecare.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update the authenticated user's profile")
    public UserResponse updateProfile(@PathVariable UUID id,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(id, request);
    }

    @PutMapping("/{id}/password")
    @Operation(summary = "Change the authenticated user's password")
    public UserResponse changePassword(@PathVariable UUID id,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        return userService.changePassword(id, request);
    }
}
