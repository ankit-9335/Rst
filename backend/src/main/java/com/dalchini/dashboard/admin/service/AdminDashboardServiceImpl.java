package com.dalchini.dashboard.admin.service;

import com.dalchini.common.dto.PagedResponse;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.dashboard.admin.dto.AdminDashboardStatsResponse;
import com.dalchini.dashboard.admin.dto.AdminPasswordResetRequest;
import com.dalchini.dashboard.admin.dto.AdminUserResponse;
import com.dalchini.dashboard.admin.dto.CreateStaffRequest;
import com.dalchini.delivery.entity.DeliveryPartner;
import com.dalchini.delivery.repository.DeliveryPartnerRepository;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.Role;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AdminUserResponse createStaff(CreateStaffRequest request) {
        Role targetRole = request.getRole();
        if (targetRole == Role.CUSTOMER) {
            throw new BadRequestException("This endpoint is reserved for creating staff accounts (OWNER, DELIVERY_PARTNER, ADMIN)");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("User with email '" + request.getEmail() + "' already exists");
        }

        if (userRepository.existsByPhone(request.getPhone())) {
            throw new BadRequestException("User with phone '" + request.getPhone() + "' already exists");
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail().toLowerCase().trim())
                .phone(request.getPhone().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(targetRole)
                .isActive(true)
                .isEmailVerified(true)
                .build();

        User savedUser = userRepository.save(user);

        DeliveryPartner savedPartner = null;
        if (targetRole == Role.DELIVERY_PARTNER) {
            DeliveryPartner partner = DeliveryPartner.builder()
                    .user(savedUser)
                    .vehicleType(request.getVehicleType() != null ? request.getVehicleType() : "Bike")
                    .vehicleNumber(request.getVehicleNumber() != null ? request.getVehicleNumber() : "PENDING")
                    .isAvailable(false)
                    .isActive(true)
                    .build();
            savedPartner = deliveryPartnerRepository.save(partner);
            log.info("Delivery partner profile created for user {}", savedUser.getEmail());
        }

        log.info("Admin created staff user {} with role {}", savedUser.getEmail(), targetRole);
        return mapToAdminUserResponse(savedUser, savedPartner);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AdminUserResponse> getUsers(Role role, String search, Pageable pageable) {
        String cleanSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        Page<User> userPage = userRepository.searchUsers(role, cleanSearch, pageable);

        Page<AdminUserResponse> responsePage = userPage.map(u -> {
            DeliveryPartner partner = null;
            if (u.getRole() == Role.DELIVERY_PARTNER) {
                partner = deliveryPartnerRepository.findByUserId(u.getId()).orElse(null);
            }
            return mapToAdminUserResponse(u, partner);
        });

        return PagedResponse.of(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        DeliveryPartner partner = null;
        if (user.getRole() == Role.DELIVERY_PARTNER) {
            partner = deliveryPartnerRepository.findByUserId(user.getId()).orElse(null);
        }
        return mapToAdminUserResponse(user, partner);
    }

    @Override
    @Transactional
    public AdminUserResponse toggleUserActive(Long userId, boolean active) {
        Long currentAdminId = getCurrentUserId();
        if (currentAdminId.equals(userId)) {
            throw new BadRequestException("You cannot deactivate your own admin account");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setActive(active);
        User savedUser = userRepository.save(user);

        DeliveryPartner partner = null;
        if (user.getRole() == Role.DELIVERY_PARTNER) {
            Optional<DeliveryPartner> partnerOpt = deliveryPartnerRepository.findByUserId(user.getId());
            if (partnerOpt.isPresent()) {
                partner = partnerOpt.get();
                partner.setActive(active);
                partner = deliveryPartnerRepository.save(partner);
            }
        }

        log.info("User {} active status updated to {}", user.getEmail(), active);
        return mapToAdminUserResponse(savedUser, partner);
    }

    @Override
    @Transactional
    public void resetUserPassword(Long userId, AdminPasswordResetRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Admin reset password for user: {}", user.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getAdminStats() {
        long totalUsers = userRepository.count();
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);
        long totalDeliveryPartners = userRepository.countByRole(Role.DELIVERY_PARTNER);
        long totalOwners = userRepository.countByRole(Role.OWNER);
        long totalAdmins = userRepository.countByRole(Role.ADMIN);

        long totalOrders = orderRepository.count();
        long totalDelivered = orderRepository.countByStatus(OrderStatus.DELIVERED);
        long totalCancelled = orderRepository.countByStatus(OrderStatus.CANCELLED);

        long pendingCount = orderRepository.countByStatus(OrderStatus.PENDING);
        long confirmedCount = orderRepository.countByStatus(OrderStatus.CONFIRMED);
        long preparingCount = orderRepository.countByStatus(OrderStatus.PREPARING);
        long readyCount = orderRepository.countByStatus(OrderStatus.READY_FOR_PICKUP);
        long outForDeliveryCount = orderRepository.countByStatus(OrderStatus.OUT_FOR_DELIVERY);
        long activeOrders = pendingCount + confirmedCount + preparingCount + readyCount + outForDeliveryCount;

        BigDecimal totalRevenue = orderRepository.sumTotalPlatformRevenue();
        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        BigDecimal aov = totalDelivered > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalDelivered), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return AdminDashboardStatsResponse.builder()
                .totalUsers(totalUsers)
                .totalCustomers(totalCustomers)
                .totalDeliveryPartners(totalDeliveryPartners)
                .totalOwners(totalOwners)
                .totalAdmins(totalAdmins)
                .totalOrders(totalOrders)
                .totalDeliveredOrders(totalDelivered)
                .totalCancelledOrders(totalCancelled)
                .activeOrders(activeOrders)
                .totalPlatformRevenue(totalRevenue)
                .overallAverageOrderValue(aov)
                .build();
    }

    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            return ((SecurityUser) principal).getId();
        }
        throw new IllegalStateException("User not authenticated");
    }

    private AdminUserResponse mapToAdminUserResponse(User user, DeliveryPartner partner) {
        return AdminUserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .active(user.isActive())
                .emailVerified(user.isEmailVerified())
                .createdAt(user.getCreatedAt())
                .deliveryPartnerId(partner != null ? partner.getId() : null)
                .vehicleType(partner != null ? partner.getVehicleType() : null)
                .vehicleNumber(partner != null ? partner.getVehicleNumber() : null)
                .partnerAvailable(partner != null ? partner.isAvailable() : null)
                .build();
    }
}
