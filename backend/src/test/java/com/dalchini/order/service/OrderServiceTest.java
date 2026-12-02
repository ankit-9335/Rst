package com.dalchini.order.service;

import com.dalchini.address.repository.AddressRepository;
import com.dalchini.cart.repository.CartRepository;
import com.dalchini.coupon.repository.CouponRepository;
import com.dalchini.coupon.repository.CouponUsageRepository;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ForbiddenException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.notification.service.NotificationService;
import com.dalchini.payment.gateway.PaymentGateway;
import com.dalchini.payment.repository.PaymentRepository;
import com.dalchini.payment.repository.RefundRepository;
import com.dalchini.order.dto.OrderRequest;
import com.dalchini.order.dto.OrderResponse;
import com.dalchini.order.dto.OrderStatusUpdateRequest;
import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.Role;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponUsageRepository couponUsageRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private OrderServiceImpl orderService;

    private User testUser;
    private SecurityUser securityUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("customer@dalchini.com");
        testUser.setRole(Role.CUSTOMER);

        securityUser = new SecurityUser(testUser);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(securityUser, null, securityUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("createOrder throws BadRequestException if cart is empty")
    void testCreateOrderEmptyCart() {
        OrderRequest request = new OrderRequest();
        request.setAddressId(10L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cart is empty");
    }

    @Test
    @DisplayName("updateOrderStatus successfully transitions PENDING -> CONFIRMED")
    void testValidStatusTransition() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(1L);
        restaurant.setName("Dalchini");

        Order order = new Order();
        order.setId(100L);
        order.setOrderNumber("ORD-100");
        order.setStatus(OrderStatus.PENDING);
        order.setUser(testUser);
        order.setRestaurant(restaurant);
        order.setStatusHistory(new ArrayList<>());
        order.setTotalAmount(new BigDecimal("350.00"));

        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(order));
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderStatusUpdateRequest updateRequest = new OrderStatusUpdateRequest();
        updateRequest.setStatus(OrderStatus.CONFIRMED);
        updateRequest.setNotes("Confirmed by kitchen");

        OrderResponse response = orderService.updateOrderStatus(100L, updateRequest);

        assertThat(response).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getConfirmedAt()).isNotNull();
        verify(orderRepository).save(order);
        verify(notificationService).sendNotification(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("updateOrderStatus throws BadRequestException on illegal state transition")
    void testInvalidStatusTransition() {
        Order order = new Order();
        order.setId(200L);
        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.findByIdForUpdate(200L)).thenReturn(Optional.of(order));

        // PENDING cannot jump directly to DELIVERED
        OrderStatusUpdateRequest updateRequest = new OrderStatusUpdateRequest();
        updateRequest.setStatus(OrderStatus.DELIVERED);

        assertThatThrownBy(() -> orderService.updateOrderStatus(200L, updateRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot transition from PENDING to DELIVERED");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("cancelOrder cancels order when status is PENDING")
    void testCancelOrderSuccess() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(1L);
        restaurant.setName("Dalchini");

        Order order = new Order();
        order.setId(300L);
        order.setOrderNumber("ORD-300");
        order.setStatus(OrderStatus.PENDING);
        order.setUser(testUser);
        order.setRestaurant(restaurant);
        order.setStatusHistory(new ArrayList<>());
        order.setTotalAmount(new BigDecimal("200.00"));

        when(orderRepository.findByIdForUpdate(300L)).thenReturn(Optional.of(order));
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.cancelOrder(300L, "Changed my mind");

        assertThat(response).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getCancellationReason()).isEqualTo("Changed my mind");
        assertThat(order.getCancelledAt()).isNotNull();
    }

    @Test
    @DisplayName("cancelOrder throws ForbiddenException when a different customer attempts to cancel")
    void testCancelOrderUnauthorizedUser() {
        User otherUser = new User();
        otherUser.setId(999L);
        otherUser.setEmail("victim@dalchini.com");
        otherUser.setRole(Role.CUSTOMER);

        Order order = new Order();
        order.setId(400L);
        order.setStatus(OrderStatus.PENDING);
        order.setUser(otherUser);

        when(orderRepository.findByIdForUpdate(400L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(400L, "Malicious cancel"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("not authorized");

        verify(orderRepository, never()).save(any());
    }
}
