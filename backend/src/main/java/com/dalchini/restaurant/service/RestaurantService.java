package com.dalchini.restaurant.service;

import com.dalchini.restaurant.dto.RestaurantResponse;
import com.dalchini.restaurant.dto.RestaurantUpdateRequest;

public interface RestaurantService {
    RestaurantResponse getRestaurant();
    RestaurantResponse updateRestaurant(RestaurantUpdateRequest request);
    RestaurantResponse toggleStoreStatus(boolean isOpen);
    RestaurantResponse toggleOrderAcceptance(boolean isAccepting);
}
