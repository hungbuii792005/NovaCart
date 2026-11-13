package com.ecommerce.user.service;

import com.ecommerce.user.dto.AddressRequest;
import com.ecommerce.user.dto.AddressResponse;

import java.util.List;

public interface AddressService {
    List<AddressResponse> findMine(String email);

    AddressResponse create(String email, AddressRequest request);

    AddressResponse update(String email, Long id, AddressRequest request);

    void delete(String email, Long id);
}
