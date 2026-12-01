package com.dalchini.restaurant.service;

import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.restaurant.dto.RestaurantResponse;
import com.dalchini.restaurant.dto.RestaurantUpdateRequest;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.ZoneId;

@Slf4j
@Service
@RequiredArgsConstructor
public class RestaurantServiceImpl implements RestaurantService {

    private static final ZoneId STORE_ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalTime DEFAULT_OPENING = LocalTime.of(9, 0);
    private static final LocalTime DEFAULT_CLOSING = LocalTime.of(23, 0);

    private final RestaurantRepository restaurantRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public RestaurantResponse getRestaurant() {
        return mapToResponse(getInternalRestaurant());
    }

    @Override
    @Transactional
    public RestaurantResponse updateRestaurant(RestaurantUpdateRequest request) {
        Restaurant restaurant = getInternalRestaurant();

        restaurant.setName(request.getName());
        restaurant.setDescription(request.getDescription());
        restaurant.setAddressLine(request.getAddress());
        restaurant.setPhone(request.getPhone());
        restaurant.setEmail(request.getEmail());
        restaurant.setOpen(request.isOpen());
        restaurant.setAcceptingOrders(request.isAcceptingOrders());

        String openingHoursJson = String.format("{\"opening\": \"%s\", \"closing\": \"%s\"}",
                request.getOpeningTime(), request.getClosingTime());
        restaurant.setOpeningHours(openingHoursJson);

        restaurant.setMinOrderAmount(request.getMinimumOrderAmount());
        restaurant.setDeliveryFee(request.getBaseDeliveryFee());
        restaurant.setTaxRatePercent(request.getTaxRate());

        Restaurant saved = restaurantRepository.save(restaurant);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public RestaurantResponse toggleStoreStatus(boolean isOpen) {
        Restaurant restaurant = getInternalRestaurant();
        restaurant.setOpen(isOpen);
        restaurant.setManualClosed(!isOpen);
        return mapToResponse(restaurantRepository.save(restaurant));
    }

    @Override
    @Transactional
    public RestaurantResponse toggleOrderAcceptance(boolean isAccepting) {
        Restaurant restaurant = getInternalRestaurant();
        restaurant.setAcceptingOrders(isAccepting);
        return mapToResponse(restaurantRepository.save(restaurant));
    }

    /** Automatically open store at 9:00 AM IST daily unless manually closed by owner */
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void autoOpenStore() {
        restaurantRepository.findAll().stream().findFirst().ifPresent(r -> {
            if (r.isManualClosed()) {
                log.info("Skipping 09:00 IST auto-open because store is manually closed");
                return;
            }
            r.setOpen(true);
            restaurantRepository.save(r);
            log.info("Store auto-opened at 09:00 IST (preserving owner acceptingOrders={})", r.isAcceptingOrders());
        });
    }

    /** Automatically close store at 11:00 PM (23:00) IST daily */
    @Scheduled(cron = "0 0 23 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void autoCloseStore() {
        restaurantRepository.findAll().stream().findFirst().ifPresent(r -> {
            r.setOpen(false);
            r.setAcceptingOrders(false);
            restaurantRepository.save(r);
            log.info("Store auto-closed at 23:00 IST");
        });
    }

    public static boolean isWithinOperatingHours(LocalTime opening, LocalTime closing) {
        LocalTime now = LocalTime.now(STORE_ZONE);
        if (closing.isAfter(opening)) {
            return !now.isBefore(opening) && now.isBefore(closing);
        }
        // Overnight schedule fallback
        return !now.isBefore(opening) || now.isBefore(closing);
    }

    private LocalTime[] parseOperatingHours(String json) {
        LocalTime open = DEFAULT_OPENING;
        LocalTime close = DEFAULT_CLOSING;
        if (json != null && !json.isBlank()) {
            try {
                JsonNode node = objectMapper.readTree(json);
                if (node.has("opening")) {
                    open = LocalTime.parse(node.get("opening").asText());
                }
                if (node.has("closing")) {
                    close = LocalTime.parse(node.get("closing").asText());
                }
            } catch (Exception ignored) {
                // Fall back to default 09:00 - 23:00
            }
        }
        return new LocalTime[]{open, close};
    }

    private Restaurant getInternalRestaurant() {
        return restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
    }

    private RestaurantResponse mapToResponse(Restaurant restaurant) {
        LocalTime[] hours = parseOperatingHours(restaurant.getOpeningHours());
        boolean withinHours = isWithinOperatingHours(hours[0], hours[1]);
        boolean effectivelyOpen = restaurant.isOpen() && !restaurant.isManualClosed() && withinHours;

        String fullAddress = restaurant.getAddressLine();
        if (restaurant.getCity() != null && !restaurant.getCity().isBlank()) {
            fullAddress = (fullAddress != null ? fullAddress + ", " : "") + restaurant.getCity();
            if (restaurant.getState() != null && !restaurant.getState().isBlank()) {
                fullAddress += ", " + restaurant.getState();
            }
        }

        return RestaurantResponse.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .description(restaurant.getDescription())
                .address(fullAddress)
                .phone(restaurant.getPhone())
                .email(restaurant.getEmail())
                .open(effectivelyOpen)
                .acceptingOrders(restaurant.isAcceptingOrders() && withinHours)
                .openingTime(hours[0])
                .closingTime(hours[1])
                .minimumOrderAmount(restaurant.getMinOrderAmount())
                .baseDeliveryFee(restaurant.getDeliveryFee())
                .taxRate(restaurant.getTaxRatePercent())
                .packagingCharge(java.math.BigDecimal.ZERO)
                .build();
    }
}
