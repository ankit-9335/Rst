package com.dalchini.address.service;

import com.dalchini.address.dto.AddressRequest;
import com.dalchini.address.dto.AddressResponse;

import java.util.List;

public interface AddressService {
    List<AddressResponse> getUserAddresses();
    AddressResponse getAddressById(Long id);
    AddressResponse addAddress(AddressRequest request);
    AddressResponse updateAddress(Long id, AddressRequest request);
    AddressResponse setDefaultAddress(Long id);
    void deleteAddress(Long id);
}
