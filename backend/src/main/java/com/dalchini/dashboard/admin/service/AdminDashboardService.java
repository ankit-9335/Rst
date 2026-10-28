package com.dalchini.dashboard.admin.service;

import com.dalchini.common.dto.PagedResponse;
import com.dalchini.dashboard.admin.dto.AdminDashboardStatsResponse;
import com.dalchini.dashboard.admin.dto.AdminPasswordResetRequest;
import com.dalchini.dashboard.admin.dto.AdminUserResponse;
import com.dalchini.dashboard.admin.dto.CreateStaffRequest;
import com.dalchini.user.entity.Role;
import org.springframework.data.domain.Pageable;

public interface AdminDashboardService {
    AdminUserResponse createStaff(CreateStaffRequest request);
    PagedResponse<AdminUserResponse> getUsers(Role role, String search, Pageable pageable);
    AdminUserResponse getUserById(Long userId);
    AdminUserResponse toggleUserActive(Long userId, boolean active);
    void resetUserPassword(Long userId, AdminPasswordResetRequest request);
    AdminDashboardStatsResponse getAdminStats();
}
