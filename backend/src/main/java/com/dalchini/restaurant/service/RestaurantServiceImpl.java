package com.dalchini.restaurant.service;

import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.restaurant.dto.RestaurantResponse;
import com.dalchini.restaurant.dto.RestaurantUpdateRequest;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RestaurantServiceImpl implements RestaurantService {

    private final RestaurantRepository restaurantRepository;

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
        // Since DB uses JSON string for openingHours, we serialize it or just don't touch it here
        // If we want to persist opening/closing time, we could store it in JSON
        // For now, let's keep it simple and skip setting them or we can put it in openingHours
        String openingHoursJson = String.format("{\"opening\": \"%s\", \"closing\": \"%s\"}", 
            request.getOpeningTime(), request.getClosingTime());
        restaurant.setOpeningHours(openingHoursJson);
        
        restaurant.setMinOrderAmount(request.getMinimumOrderAmount());
        restaurant.setDeliveryFee(request.getBaseDeliveryFee());
        restaurant.setTaxRatePercent(request.getTaxRate());
        // packaging charge is not in Restaurant entity, skip or add to JSON
        
        Restaurant saved = restaurantRepository.save(restaurant);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public RestaurantResponse toggleStoreStatus(boolean isOpen) {
        Restaurant restaurant = getInternalRestaurant();
        restaurant.setOpen(isOpen);
        return mapToResponse(restaurantRepository.save(restaurant));
    }

    @Override
    @Transactional
    public RestaurantResponse toggleOrderAcceptance(boolean isAccepting) {
        Restaurant restaurant = getInternalRestaurant();
        restaurant.setAcceptingOrders(isAccepting);
        return mapToResponse(restaurantRepository.save(restaurant));
    }

    private Restaurant getInternalRestaurant() {
        // Since it's a single-restaurant system, always fetch the first one
        return restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
    }

    private RestaurantResponse mapToResponse(Restaurant restaurant) {
        return RestaurantResponse.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .description(restaurant.getDescription())
                .address(restaurant.getAddressLine())
                .phone(restaurant.getPhone())
                .email(restaurant.getEmail())
                .open(restaurant.isOpen())
                .acceptingOrders(restaurant.isAcceptingOrders())
                // We'd parse openingHours JSON here, skip for mock simplicity
                .minimumOrderAmount(restaurant.getMinOrderAmount())
                .baseDeliveryFee(restaurant.getDeliveryFee())
                .taxRate(restaurant.getTaxRatePercent())
                .packagingCharge(java.math.BigDecimal.ZERO)
                .build();
    }
}
