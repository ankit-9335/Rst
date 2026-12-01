package com.dalchini.notification.websocket;

import com.dalchini.delivery.entity.DeliveryAssignmentStatus;
import com.dalchini.delivery.repository.DeliveryAssignmentRepository;
import com.dalchini.order.entity.Order;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.security.CustomUserDetailsService;
import com.dalchini.security.JwtTokenProvider;
import com.dalchini.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final OrderRepository orderRepository;
    private final DeliveryAssignmentRepository deliveryAssignmentRepository;

    @Value("${app.cors.allowed-origins}")
    private String[] allowedOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // In-memory message broker prefixes
        // /topic -> broadcast (e.g. /topic/kitchen-orders, /topic/delivery-queue)
        // /queue -> user-specific messages (e.g. /queue/notifications)
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins)
                .withSockJS();

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }

                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String authHeader = accessor.getFirstNativeHeader("Authorization");
                    if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                        throw new AccessDeniedException("Missing or invalid WebSocket Authorization header");
                    }
                    String token = authHeader.substring(7);
                    if (!jwtTokenProvider.validateToken(token)) {
                        throw new AccessDeniedException("Invalid or expired WebSocket JWT token");
                    }
                    String email = jwtTokenProvider.getEmailFromToken(token);
                    UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                    if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
                        throw new AccessDeniedException("User account is inactive");
                    }
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    accessor.setUser(auth);
                } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                    validateSubscriptionAuthorization(accessor);
                }
                return message;
            }
        });
    }

    private void validateSubscriptionAuthorization(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }
        if (!(accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth)
                || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new AccessDeniedException("Unauthenticated WebSocket subscription rejected");
        }

        String role = user.getRole();
        boolean isOwnerOrAdmin = "OWNER".equals(role) || "ADMIN".equals(role);

        if ("/topic/kitchen-orders".equals(destination) && !isOwnerOrAdmin && !"STAFF".equals(role)) {
            throw new AccessDeniedException("Not authorized to subscribe to kitchen orders");
        }
        if ("/topic/delivery-queue".equals(destination) && !isOwnerOrAdmin && !"DELIVERY_PARTNER".equals(role)) {
            throw new AccessDeniedException("Not authorized to subscribe to delivery queue");
        }
        if (destination.startsWith("/topic/notifications/user-") || destination.startsWith("/topic/orders/user-")) {
            String expectedSuffix = "user-" + user.getId();
            if (!destination.endsWith(expectedSuffix) && !isOwnerOrAdmin) {
                throw new AccessDeniedException("Not authorized to subscribe to another user's channel");
            }
        }
        if (destination.startsWith("/topic/orders/order-")) {
            if (isOwnerOrAdmin || "STAFF".equals(role)) {
                return;
            }
            Long orderId;
            try {
                orderId = Long.parseLong(destination.substring("/topic/orders/order-".length()));
            } catch (NumberFormatException e) {
                throw new AccessDeniedException("Invalid order subscription destination");
            }
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new AccessDeniedException("Order not found"));
            boolean isOrderCustomer = order.getUser() != null && order.getUser().getId().equals(user.getId());
            boolean isAssignedPartner = "DELIVERY_PARTNER".equals(role)
                    && deliveryAssignmentRepository.findFirstByOrderIdAndStatusNot(orderId, DeliveryAssignmentStatus.CANCELLED)
                            .map(da -> da.getDeliveryPartner() != null && da.getDeliveryPartner().getUser() != null
                                    && da.getDeliveryPartner().getUser().getId().equals(user.getId()))
                            .orElse(false);
            if (!isOrderCustomer && !isAssignedPartner) {
                throw new AccessDeniedException("Not authorized to subscribe to this order's updates");
            }
        }
    }
}
