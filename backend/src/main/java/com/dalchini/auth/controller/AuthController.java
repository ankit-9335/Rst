package com.dalchini.auth.controller;

import com.dalchini.auth.dto.AuthResponse;
import com.dalchini.auth.dto.LoginRequest;
import com.dalchini.auth.dto.RegisterRequest;
import com.dalchini.auth.dto.UserResponse;
import com.dalchini.auth.service.AuthService;
import com.dalchini.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return ApiResponse.success(authService.login(request, response));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        return ApiResponse.success(authService.registerCustomer(request, response), "Registration successful");
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(
            @CookieValue(name = "refresh_token", required = false) String refreshTokenCookie,
            HttpServletRequest request,
            HttpServletResponse response) {
        
        // Allow passing token in Authorization header as well for non-web clients
        String token = refreshTokenCookie;
        if (token == null) {
            String bearerToken = request.getHeader("Authorization");
            if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
                token = bearerToken.substring(7);
            }
        }
        
        return ApiResponse.success(authService.refreshToken(token, response));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @CookieValue(name = "refresh_token", required = false) String refreshTokenCookie,
            HttpServletRequest request,
            HttpServletResponse response) {
        
        String token = refreshTokenCookie;
        if (token == null) {
            String bearerToken = request.getHeader("Authorization");
            if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
                token = bearerToken.substring(7);
            }
        }
        
        authService.logout(token, response);
        return ApiResponse.success(null, "Logged out successfully");
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> getCurrentUser() {
        return ApiResponse.success(authService.getCurrentUser());
    }
}
