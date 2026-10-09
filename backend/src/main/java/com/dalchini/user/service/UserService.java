package com.dalchini.user.service;

import com.dalchini.auth.dto.UserResponse;
import com.dalchini.user.dto.UserProfileRequest;

public interface UserService {
    UserResponse updateProfile(UserProfileRequest request);
}
