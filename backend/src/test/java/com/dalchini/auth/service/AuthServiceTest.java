package com.dalchini.auth.service;

import com.dalchini.auth.dto.AuthResponse;
import com.dalchini.auth.dto.LoginRequest;
import com.dalchini.auth.dto.RegisterRequest;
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
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RateLimitingService rateLimitingService;

    @InjectMocks
    private AuthServiceImpl authService;

    private HttpServletResponse response;

    @BeforeEach
    void setUp() {
        response = new MockHttpServletResponse();
        ReflectionTestUtils.setField(authService, "refreshTokenExpiryMs", 604800000L);
    }

    @Test
    @DisplayName("registerCustomer successfully registers user and generates tokens")
    void testRegisterCustomerSuccess() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("newuser@dalchini.com");
        request.setPhone("9876543210");
        request.setPassword("password123");
        request.setFirstName("Rohan");
        request.setLastName("Sharma");

        when(rateLimitingService.tryConsumeRegister(request.getEmail())).thenReturn(true);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.existsByPhone(request.getPhone())).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashedPassword");

        User savedUser = new User();
        savedUser.setId(10L);
        savedUser.setEmail(request.getEmail());
        savedUser.setPhone(request.getPhone());
        savedUser.setPasswordHash("hashedPassword");
        savedUser.setFirstName("Rohan");
        savedUser.setLastName("Sharma");
        savedUser.setRole(Role.CUSTOMER);
        savedUser.setActive(true);

        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(tokenProvider.generateAccessToken(any(SecurityUser.class))).thenReturn("access-token-123");

        RefreshToken mockRefreshToken = new RefreshToken();
        mockRefreshToken.setTokenHash("raw-refresh-token-xyz");
        when(refreshTokenService.createRefreshToken(eq(10L))).thenReturn(mockRefreshToken);

        AuthResponse authResponse = authService.registerCustomer(request, response);

        assertThat(authResponse).isNotNull();
        assertThat(authResponse.getAccessToken()).isEqualTo("access-token-123");
        assertThat(authResponse.getUser().getEmail()).isEqualTo("newuser@dalchini.com");
        assertThat(authResponse.getUser().getRole()).isEqualTo(Role.CUSTOMER);

        verify(userRepository).save(any(User.class));
        verify(refreshTokenService).createRefreshToken(10L);
    }

    @Test
    @DisplayName("registerCustomer throws ConflictException if email exists")
    void testRegisterCustomerEmailConflict() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("existing@dalchini.com");

        when(rateLimitingService.tryConsumeRegister(request.getEmail())).thenReturn(true);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.registerCustomer(request, response))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email is already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("registerCustomer throws BadRequestException if rate limit exceeded")
    void testRegisterCustomerRateLimit() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("spam@dalchini.com");

        when(rateLimitingService.tryConsumeRegister(request.getEmail())).thenReturn(false);

        assertThatThrownBy(() -> authService.registerCustomer(request, response))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Too many registration attempts");

        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    @DisplayName("login succeeds and returns access token")
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest("user@dalchini.com", "pass123");

        when(rateLimitingService.tryConsumeLogin(request.getEmail())).thenReturn(true);

        User user = new User();
        user.setId(5L);
        user.setEmail(request.getEmail());
        user.setRole(Role.CUSTOMER);
        user.setActive(true);
        SecurityUser securityUser = new SecurityUser(user);

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(securityUser);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);

        when(tokenProvider.generateAccessToken(securityUser)).thenReturn("login-access-token");
        RefreshToken mockRefreshToken = new RefreshToken();
        mockRefreshToken.setTokenHash("refresh-token-hash");
        when(refreshTokenService.createRefreshToken(5L)).thenReturn(mockRefreshToken);

        AuthResponse authResponse = authService.login(request, response);

        assertThat(authResponse.getAccessToken()).isEqualTo("login-access-token");
        assertThat(authResponse.getUser().getEmail()).isEqualTo("user@dalchini.com");
    }

    @Test
    @DisplayName("login throws UnauthorizedException when credentials are invalid")
    void testLoginBadCredentials() {
        LoginRequest request = new LoginRequest("user@dalchini.com", "wrongpass");

        when(rateLimitingService.tryConsumeLogin(request.getEmail())).thenReturn(true);
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request, response))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid email or password");
    }
}
