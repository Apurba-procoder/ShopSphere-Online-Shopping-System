package com.shopsphere.user.service;

import com.shopsphere.user.dto.AddressDto;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.entity.UserAddress;
import com.shopsphere.user.repository.UserAddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final UserAddressRepository addressRepository;

    public AddressService(UserAddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    public List<UserAddress> getCustomerAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public UserAddress addAddress(User user, AddressDto dto) {
        UserAddress address = new UserAddress();
        address.setUser(user);
        address.setRecipientName(dto.getRecipientName().trim());
        address.setPhone(dto.getPhone().trim());
        address.setAddressLine1(dto.getAddressLine1().trim());
        address.setAddressLine2(dto.getAddressLine2() != null ? dto.getAddressLine2().trim() : null);
        address.setCity(dto.getCity().trim());
        address.setState(dto.getState().trim());
        address.setPostalCode(dto.getPostalCode().trim());
        address.setCountry(dto.getCountry() != null ? dto.getCountry().trim() : "India");
        address.setIsDefault(dto.getIsDefault() != null ? dto.getIsDefault() : false);

        return addressRepository.save(address);
    }
}
