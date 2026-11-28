package com.shopsphere.user.service;

import com.shopsphere.user.dto.ProfileUpdateDto;
import com.shopsphere.user.dto.RegisterCustomerDto;
import com.shopsphere.user.dto.RegisterSellerDto;
import com.shopsphere.user.entity.SellerProfile;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.SellerProfileRepository;
import com.shopsphere.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, 
                       SellerProfileRepository sellerProfileRepository, 
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerCustomer(RegisterCustomerDto dto) {
        // FR-UM-03: Reject duplicate email or mobile
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }
        if (userRepository.existsByMobile(dto.getMobile())) {
            throw new IllegalArgumentException("Mobile number is already registered");
        }

        // FR-UM-01: Create active customer with BCrypt hash
        User user = new User(
                dto.getEmail().trim().toLowerCase(),
                dto.getMobile().trim(),
                passwordEncoder.encode(dto.getPassword()),
                dto.getFullName().trim(),
                User.Role.ROLE_CUSTOMER,
                User.AccountStatus.ACTIVE
        );

        return userRepository.save(user);
    }

    @Transactional
    public User registerSeller(RegisterSellerDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }
        if (userRepository.existsByMobile(dto.getMobile())) {
            throw new IllegalArgumentException("Mobile number is already registered");
        }

        // FR-UM-04: Create seller in PENDING_APPROVAL and attach seller_profiles row
        User user = new User(
                dto.getEmail().trim().toLowerCase(),
                dto.getMobile().trim(),
                passwordEncoder.encode(dto.getPassword()),
                dto.getFullName().trim(),
                User.Role.ROLE_SELLER,
                User.AccountStatus.PENDING_APPROVAL
        );
        user = userRepository.save(user);

        SellerProfile profile = new SellerProfile();
        profile.setUser(user);
        profile.setStoreName(dto.getStoreName().trim());
        profile.setStoreDescription(dto.getStoreDescription() != null ? dto.getStoreDescription().trim() : null);
        profile.setGstinOrId(dto.getGstinOrId() != null ? dto.getGstinOrId().trim() : null);
        sellerProfileRepository.save(profile);

        return user;
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateDto dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // If mobile changed, check for duplicate
        if (!user.getMobile().equals(dto.getMobile().trim())) {
            if (userRepository.existsByMobile(dto.getMobile().trim())) {
                throw new IllegalArgumentException("Mobile number is already in use by another account");
            }
            user.setMobile(dto.getMobile().trim());
        }

        user.setFullName(dto.getFullName().trim());
        return userRepository.save(user);
    }
}
