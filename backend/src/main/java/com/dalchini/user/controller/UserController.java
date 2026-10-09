package com.dalchini.user.controller;

import com.dalchini.auth.dto.UserResponse;
import com.dalchini.common.dto.ApiResponse;
import com.dalchini.user.dto.UserProfileRequest;
import com.dalchini.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping("/profile")
    public ApiResponse<UserResponse> updateProfile(@Valid @RequestBody UserProfileRequest request) {
        return ApiResponse.success(userService.updateProfile(request), "Profile updated successfully");
    }
}
