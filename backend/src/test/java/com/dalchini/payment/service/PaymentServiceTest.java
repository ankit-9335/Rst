package com.dalchini.payment.service;

import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.notification.service.NotificationService;
import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.payment.dto.InitiatePaymentRequest;
import com.dalchini.payment.dto.PaymentResponse;
import com.dalchini.payment.dto.VerifyPaymentRequest;
import com.dalchini.payment.entity.Payment;
import com.dalchini.payment.entity.PaymentStatus;
import com.dalchini.payment.gateway.PaymentGateway;
import com.dalchini.payment.repository.PaymentRepository;
import com.dalchini.payment.repository.ProcessedWebhookEventRepository;
import com.dalchini.payment.repository.RefundRepository;
import com.dalchini.security.RateLimitingService;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.Role;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private ProcessedWebhookEventRepository processedWebhookEventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private RateLimitingService rateLimitingService;

    @Mock
    private PaymentFailureAuditService paymentFailureAuditService;

    @Mock
    private Environment environment;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private User testUser;
    private Order testOrder;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("customer@dalchini.com");
        testUser.setRole(Role.CUSTOMER);

        SecurityUser securityUser = new SecurityUser(testUser);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(securityUser, null, securityUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        testOrder = new Order();
        testOrder.setId(10L);
        testOrder.setOrderNumber("ORD-001");
        testOrder.setStatus(OrderStatus.PENDING);
        testOrder.setUser(testUser);
        testOrder.setTotalAmount(new BigDecimal("450.00"));
        testOrder.setStatusHistory(new ArrayList<>());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("initiatePayment creates razorpay order and saves payment record")
    void testInitiatePaymentSuccess() {
        InitiatePaymentRequest request = new InitiatePaymentRequest(10L);

        when(rateLimitingService.tryConsumePayment("10")).thenReturn(true);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.empty());

        Map<String, Object> gatewayResponse = Map.of(
                "id", "order_rzp_123",
                "amount", 45000L,
                "currency", "INR",
                "status", "created"
        );
        when(paymentGateway.createOrder(eq(new BigDecimal("450.00")), eq("INR"), anyString()))
                .thenReturn(gatewayResponse);

        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.initiatePayment(request);

        assertThat(response).isNotNull();
        assertThat(response.getRazorpayOrderId()).isEqualTo("order_rzp_123");
        assertThat(response.getAmount()).isEqualByComparingTo("450.00");
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    @DisplayName("initiatePayment throws BadRequestException when rate limited")
    void testInitiatePaymentRateLimited() {
        InitiatePaymentRequest request = new InitiatePaymentRequest(10L);
        when(rateLimitingService.tryConsumePayment("10")).thenReturn(false);

        assertThatThrownBy(() -> paymentService.initiatePayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Too many payment attempts");

        verify(orderRepository, never()).findById(any());
    }

    @Test
    @DisplayName("verifyPayment succeeds with valid signature and confirms order")
    void testVerifyPaymentSuccess() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_rzp_123", "pay_rzp_456", "valid_sig");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_rzp_123");
        payment.setAmount(new BigDecimal("450.00"));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature("order_rzp_123", "pay_rzp_456", "valid_sig")).thenReturn(true);
        when(paymentGateway.fetchPaymentDetails("pay_rzp_456")).thenReturn(Map.of(
                "status", "captured",
                "order_id", "order_rzp_123",
                "amount", 45000L,
                "currency", "INR",
                "method", "upi"
        ));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse response = paymentService.verifyPayment(request);

        assertThat(response).isNotNull();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.getRazorpayPaymentId()).isEqualTo("pay_rzp_456");
        assertThat(testOrder.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(testOrder.getConfirmedAt()).isNotNull();

        verify(orderRepository).save(testOrder);
        verify(notificationService).sendNotification(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("verifyPayment marks payment FAILED and throws BadRequestException on invalid signature")
    void testVerifyPaymentInvalidSignature() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_rzp_123", "pay_rzp_fake", "bad_sig");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_rzp_123");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature("order_rzp_123", "pay_rzp_fake", "bad_sig")).thenReturn(false);

        assertThatThrownBy(() -> paymentService.verifyPayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid payment signature");

        verify(paymentFailureAuditService).recordFailedSignature(1L, "Signature verification failed");
        assertThat(testOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("verifyPayment rejects cross-order Razorpay order ID mismatch")
    void testVerifyPaymentOrderIdMismatch() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_rzp_OTHER", "pay_rzp_111", "valid_sig");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_rzp_123");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.verifyPayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not match");

        verify(paymentGateway, never()).verifySignature(any(), any(), any());
    }

    @Test
    @DisplayName("processWebhook rejects requests with invalid signature")
    void testProcessWebhookInvalidSignature() {
        when(paymentGateway.verifyWebhookSignature("{}", "bad_sig")).thenReturn(false);

        assertThatThrownBy(() -> paymentService.processWebhook("{}", "bad_sig"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid webhook signature");

        verify(paymentRepository, never()).findByRazorpayOrderId(any());
    }

    @Test
    @DisplayName("verifyPayment rejects gateway amount mismatch")
    void testVerifyPaymentGatewayAmountMismatch() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_rzp_123", "pay_rzp_456", "valid_sig");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_rzp_123");
        payment.setAmount(new BigDecimal("450.00"));
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature("order_rzp_123", "pay_rzp_456", "valid_sig")).thenReturn(true);
        // Gateway reports only 100 paise (₹1.00) instead of 45000 paise (₹450.00)
        when(paymentGateway.fetchPaymentDetails("pay_rzp_456"))
                .thenReturn(Map.of("status", "captured", "amount", 100L, "order_id", "order_rzp_123", "currency", "INR"));

        assertThatThrownBy(() -> paymentService.verifyPayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("amount mismatch");

        assertThat(testOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("verifyPayment rejects authorized status that is not captured")
    void testVerifyPaymentRejectsAuthorizedStatus() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_rzp_123", "pay_rzp_456", "valid_sig");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_rzp_123");
        payment.setAmount(new BigDecimal("450.00"));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature("order_rzp_123", "pay_rzp_456", "valid_sig")).thenReturn(true);
        when(paymentGateway.fetchPaymentDetails("pay_rzp_456"))
                .thenReturn(Map.of("status", "authorized", "amount", 45000L, "order_id", "order_rzp_123", "currency", "INR"));

        assertThatThrownBy(() -> paymentService.verifyPayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not captured");

        assertThat(testOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("verifyPayment rejects mock payment IDs under prod profile")
    void testVerifyPaymentRejectsMockInProd() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(10L, "order_mock_123", "pay_mock_456", "mock_signature");

        Payment payment = new Payment();
        payment.setId(1L);
        payment.setOrder(testOrder);
        payment.setRazorpayOrderId("order_mock_123");
        payment.setAmount(new BigDecimal("450.00"));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(testOrder));
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(true);

        assertThatThrownBy(() -> paymentService.verifyPayment(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Mock payments are not permitted");
    }
}
