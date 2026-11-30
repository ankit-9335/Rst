package com.dalchini.auth.service;

import com.dalchini.auth.dto.AuthResponse;
import com.dalchini.auth.dto.LoginRequest;
import com.dalchini.auth.dto.RegisterRequest;
import com.dalchini.auth.dto.UserResponse;
import com.dalchini.auth.entity.RefreshToken;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ConflictException;
import com.dalchini.common.exception.UnauthorizedException;
import com.dalchini.security.JwtTokenProvider;
import com.dalchini.security.RateLimitingService;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.Role;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RateLimitingService rateLimitingService;

    @Value("${app.jwt.refresh-token-expiry:604800000}")
    private long refreshTokenExpiryMs;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        if (!rateLimitingService.tryConsumeLogin(request.getEmail())) {
            throw new BadRequestException("Too many login attempts. Please try again later.");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();

            String accessToken = tokenProvider.generateAccessToken(securityUser);
            RefreshToken refreshToken = refreshTokenService.createRefreshToken(securityUser.getId());

            addRefreshTokenCookie(response, refreshToken.getTokenHash()); // Remember: tokenHash field stores raw token temporarily during creation

            return createAuthResponse(accessToken, securityUser);

        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password");
        }
    }

    @Override
    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request, HttpServletResponse response) {
        if (!rateLimitingService.tryConsumeRegister(request.getEmail())) {
            throw new BadRequestException("Too many registration attempts. Please try again later.");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email is already registered");
        }

        if (userRepository.existsByPhone(request.getPhone())) {
            throw new ConflictException("Phone number is already registered");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRole(Role.CUSTOMER);
        user.setActive(true);
        user.setEmailVerified(false);

        user = userRepository.save(user);

        // Auto login after registration
        SecurityUser securityUser = new SecurityUser(user);
        String accessToken = tokenProvider.generateAccessToken(securityUser);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());

        addRefreshTokenCookie(response, refreshToken.getTokenHash());

        return createAuthResponse(accessToken, securityUser);
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(String rawRefreshToken, HttpServletResponse response) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is required");
        }

        RefreshToken newRefreshToken = refreshTokenService.rotateRefreshToken(rawRefreshToken);
        
        // Find user manually since newRefreshToken has lazy loaded user which might fail if accessed outside transactional boundary without init
        User user = newRefreshToken.getUser();
        if (!user.isActive()) {
            throw new UnauthorizedException("Account has been deactivated");
        }
        SecurityUser securityUser = new SecurityUser(user);
        
        String accessToken = tokenProvider.generateAccessToken(securityUser);
        
        addRefreshTokenCookie(response, newRefreshToken.getTokenHash()); // Again, tokenHash has raw token

        return createAuthResponse(accessToken, securityUser);
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken, HttpServletResponse response) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            try {
                refreshTokenService.revokeToken(rawRefreshToken);
            } catch (Exception e) {
                log.error("Error revoking refresh token on logout", e);
            }
        }
        
        // Clear cookie
        ResponseCookie clearCookie = ResponseCookie.from("refresh_token", "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/auth/refresh")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clearCookie.toString());
        
        SecurityContextHolder.clearContext();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("User is not authenticated");
        }
        
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        User user = userRepository.findById(securityUser.getId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));
                
        return mapToUserResponse(user);
    }

    private void addRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/auth/refresh")
                .maxAge(refreshTokenExpiryMs / 1000)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private AuthResponse createAuthResponse(String accessToken, SecurityUser user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getAccessTokenExpiryMs() / 1000)
                .user(mapToUserResponse(user))
                .build();
    }

    private UserResponse mapToUserResponse(SecurityUser user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .role(Role.valueOf(user.getRole()))
                .build();
    }
    
    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .role(user.getRole())
                .build();
    }
}
