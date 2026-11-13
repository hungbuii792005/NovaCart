package com.ecommerce.user.service;

import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.user.dto.AddressRequest;
import com.ecommerce.user.dto.AddressResponse;
import com.ecommerce.user.entity.AddressEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.AddressRepository;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressServiceImpl implements AddressService {
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public AddressServiceImpl(UserRepository userRepository, AddressRepository addressRepository) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> findMine(String email) {
        UserEntity user = user(email);
        return addressRepository.findAllByUserIdOrderByDefaultAddressDescUpdatedAtDesc(user.getId()).stream()
                .map(this::response).toList();
    }

    @Override
    @Transactional
    public AddressResponse create(String email, AddressRequest request) {
        UserEntity user = user(email);
        if (request.defaultAddress()) {
            clearDefaults(user.getId());
        }
        AddressEntity address = new AddressEntity();
        address.setUser(user);
        apply(address, request);
        return response(addressRepository.save(address));
    }

    @Override
    @Transactional
    public AddressResponse update(String email, Long id, AddressRequest request) {
        UserEntity user = user(email);
        AddressEntity address = addressRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("address.notFound"));
        if (request.defaultAddress()) {
            clearDefaults(user.getId());
        }
        apply(address, request);
        return response(address);
    }

    @Override
    @Transactional
    public void delete(String email, Long id) {
        UserEntity user = user(email);
        AddressEntity address = addressRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("address.notFound"));
        addressRepository.delete(address);
    }

    private UserEntity user(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("resource.notFound"));
    }

    private void clearDefaults(Long userId) {
        addressRepository.findAllByUserIdOrderByDefaultAddressDescUpdatedAtDesc(userId)
                .forEach(address -> address.setDefaultAddress(false));
    }

    private void apply(AddressEntity address, AddressRequest request) {
        address.setLabel(request.label());
        address.setRecipient(request.recipient().trim());
        address.setPhone(request.phone().trim());
        address.setAddressLine(request.addressLine().trim());
        address.setDefaultAddress(request.defaultAddress());
    }

    private AddressResponse response(AddressEntity address) {
        return new AddressResponse(address.getId(), address.getLabel(), address.getRecipient(), address.getPhone(),
                address.getAddressLine(), address.isDefaultAddress());
    }
}
