package com.dalchini.address.service;

import com.dalchini.address.dto.AddressRequest;
import com.dalchini.address.dto.AddressResponse;
import com.dalchini.address.entity.Address;
import com.dalchini.address.repository.AddressRepository;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> getUserAddresses() {
        Long userId = getCurrentUserId();
        List<Address> addresses = addressRepository.findByUserIdAndDeletedAtIsNullOrderByIsDefaultDesc(userId);
        return addresses.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AddressResponse getAddressById(Long id) {
        Long userId = getCurrentUserId();
        Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        return mapToResponse(address);
    }

    @Override
    @Transactional
    public AddressResponse addAddress(AddressRequest request) {
        Long userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean isFirstAddress = addressRepository.countByUserIdAndDeletedAtIsNull(userId) == 0;
        boolean setAsDefault = isFirstAddress || request.isDefault();

        if (setAsDefault && !isFirstAddress) {
            clearDefaultAddress(userId);
        }

        Address address = new Address();
        address.setUser(user);
        updateAddressFields(address, request);
        address.setDefault(setAsDefault);

        return mapToResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(Long id, AddressRequest request) {
        Long userId = getCurrentUserId();
        Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        if (request.isDefault() && !address.isDefault()) {
            clearDefaultAddress(userId);
        }

        updateAddressFields(address, request);
        
        if (request.isDefault()) {
            address.setDefault(true);
        }

        return mapToResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public AddressResponse setDefaultAddress(Long id) {
        Long userId = getCurrentUserId();
        Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        if (!address.isDefault()) {
            clearDefaultAddress(userId);
            address.setDefault(true);
        }

        return mapToResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public void deleteAddress(Long id) {
        Long userId = getCurrentUserId();
        Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        address.setDeletedAt(LocalDateTime.now());
        addressRepository.save(address);

        // If the deleted address was the default, set another one as default
        if (address.isDefault()) {
            List<Address> remainingAddresses = addressRepository.findByUserIdAndDeletedAtIsNullOrderByIsDefaultDesc(userId);
            if (!remainingAddresses.isEmpty()) {
                Address newDefault = remainingAddresses.get(0);
                newDefault.setDefault(true);
                addressRepository.save(newDefault);
            }
        }
    }

    private void clearDefaultAddress(Long userId) {
        List<Address> addresses = addressRepository.findByUserIdAndDeletedAtIsNullOrderByIsDefaultDesc(userId);
        for (Address addr : addresses) {
            if (addr.isDefault()) {
                addr.setDefault(false);
                addressRepository.save(addr);
            }
        }
    }

    private void updateAddressFields(Address address, AddressRequest request) {
        address.setLabel(request.getLabel());
        address.setRecipientName(request.getRecipientName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setArea(request.getArea());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setLandmark(request.getLandmark());
        address.setLatitude(request.getLatitude());
        address.setLongitude(request.getLongitude());
    }

    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            return ((SecurityUser) principal).getId();
        }
        throw new IllegalStateException("User not authenticated");
    }

    private AddressResponse mapToResponse(Address address) {
        return AddressResponse.builder()
                .id(address.getId())
                .label(address.getLabel())
                .recipientName(address.getRecipientName())
                .phone(address.getPhone())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .area(address.getArea())
                .city(address.getCity())
                .state(address.getState())
                .postalCode(address.getPostalCode())
                .landmark(address.getLandmark())
                .latitude(address.getLatitude())
                .longitude(address.getLongitude())
                .isDefault(address.isDefault())
                .build();
    }
}
