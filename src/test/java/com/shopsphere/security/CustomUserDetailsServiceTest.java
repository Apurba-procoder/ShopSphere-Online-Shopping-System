package com.shopsphere.security;

import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    @DisplayName("Load user by email successfully")
    void testLoadUserByEmail() {
        User user = new User("customer@shopsphere.local", "9876543210", "$2a$12$hash", "John",
                User.Role.ROLE_CUSTOMER, User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("customer@shopsphere.local")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("customer@shopsphere.local");

        assertNotNull(details);
        assertEquals("customer@shopsphere.local", details.getUsername());
        assertTrue(details.isEnabled());
        assertTrue(details.isAccountNonLocked());
        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")));
    }

    @Test
    @DisplayName("Load user by mobile number successfully")
    void testLoadUserByMobile() {
        User user = new User("seller@shopsphere.local", "9999900002", "$2a$12$hash", "Seller",
                User.Role.ROLE_SELLER, User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("9999900002")).thenReturn(Optional.empty());
        when(userRepository.findByMobile("9999900002")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("9999900002");

        assertNotNull(details);
        assertEquals("seller@shopsphere.local", details.getUsername());
        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SELLER")));
    }

    @Test
    @DisplayName("Non-existent user throws UsernameNotFoundException")
    void testUserNotFoundThrows() {
        when(userRepository.findByEmail("unknown@shopsphere.local")).thenReturn(Optional.empty());
        when(userRepository.findByMobile("unknown@shopsphere.local")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () ->
                userDetailsService.loadUserByUsername("unknown@shopsphere.local"));
    }
}
