package com.dalchini.dashboard.admin.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.common.dto.PagedResponse;
import com.dalchini.dashboard.admin.dto.AdminDashboardStatsResponse;
import com.dalchini.dashboard.admin.dto.AdminPasswordResetRequest;
import com.dalchini.dashboard.admin.dto.AdminUserResponse;
import com.dalchini.dashboard.admin.dto.CreateStaffRequest;
import com.dalchini.dashboard.admin.service.AdminDashboardService;
import com.dalchini.user.entity.Role;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminUserResponse> createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return ApiResponse.success(adminDashboardService.createStaff(request), "Staff account created successfully");
    }

    @GetMapping("/users")
    public ApiResponse<PagedResponse<AdminUserResponse>> getUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.success(adminDashboardService.getUsers(role, search, pageable));
    }

    @GetMapping("/users/{id}")
    public ApiResponse<AdminUserResponse> getUserById(@PathVariable Long id) {
        return ApiResponse.success(adminDashboardService.getUserById(id));
    }

    @PatchMapping("/users/{id}/active")
    public ApiResponse<AdminUserResponse> toggleUserActive(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ApiResponse.success(adminDashboardService.toggleUserActive(id, active), "User active status updated");
    }

    @PostMapping("/users/{id}/reset-password")
    public ApiResponse<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody AdminPasswordResetRequest request) {
        adminDashboardService.resetUserPassword(id, request);
        return ApiResponse.success(null, "Password reset successfully");
    }

    @GetMapping("/stats")
    public ApiResponse<AdminDashboardStatsResponse> getAdminStats() {
        return ApiResponse.success(adminDashboardService.getAdminStats());
    }
}
