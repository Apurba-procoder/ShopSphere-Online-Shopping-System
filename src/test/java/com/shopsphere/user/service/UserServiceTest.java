package com.shopsphere.user.service;

import com.shopsphere.user.dto.RegisterCustomerDto;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("Customer registration hashes password and sets ACTIVE status")
    void testRegisterCustomerSuccess() {
        RegisterCustomerDto dto = new RegisterCustomerDto();
        dto.setFullName("Alice Smith");
        dto.setEmail("alice@example.com");
        dto.setMobile("9876501234");
        dto.setPassword("SecurePass@123");

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(userRepository.existsByMobile("9876501234")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass@123")).thenReturn("$2a$12$hashedPasswordString");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User registered = userService.registerCustomer(dto);

        assertNotNull(registered);
        assertEquals("alice@example.com", registered.getEmail());
        assertEquals("$2a$12$hashedPasswordString", registered.getPasswordHash());
        assertEquals(User.Role.ROLE_CUSTOMER, registered.getRole());
        assertEquals(User.AccountStatus.ACTIVE, registered.getAccountStatus());
        verify(passwordEncoder).encode("SecurePass@123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Duplicate email registration fails with meaningful exception")
    void testRegisterCustomerDuplicateEmailFails() {
        RegisterCustomerDto dto = new RegisterCustomerDto();
        dto.setEmail("existing@example.com");
        dto.setMobile("9876501234");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                userService.registerCustomer(dto));

        assertTrue(ex.getMessage().contains("Email is already registered"));
    }

    @Test
    @DisplayName("Duplicate mobile number registration fails")
    void testRegisterCustomerDuplicateMobileFails() {
        RegisterCustomerDto dto = new RegisterCustomerDto();
        dto.setEmail("unique@example.com");
        dto.setMobile("9876501234");

        when(userRepository.existsByEmail("unique@example.com")).thenReturn(false);
        when(userRepository.existsByMobile("9876501234")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                userService.registerCustomer(dto));

        assertTrue(ex.getMessage().contains("Mobile number is already registered"));
    }
}
