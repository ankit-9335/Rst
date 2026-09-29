package com.dalchini.auth.service;

import com.dalchini.auth.dto.AuthResponse;
import com.dalchini.auth.dto.LoginRequest;
import com.dalchini.auth.dto.RegisterRequest;
import com.dalchini.auth.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    AuthResponse login(LoginRequest request, HttpServletResponse response);
    AuthResponse registerCustomer(RegisterRequest request, HttpServletResponse response);
    AuthResponse refreshToken(String refreshToken, HttpServletResponse response);
    void logout(String refreshToken, HttpServletResponse response);
    UserResponse getCurrentUser();
}
