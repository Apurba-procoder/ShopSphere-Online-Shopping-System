package com.shopsphere.security;

import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomAuthenticationFailureHandlerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private CustomAuthenticationFailureHandler failureHandler;

    @Test
    @DisplayName("Failed login attempts increment counter and lock account on 5th attempt")
    void testAccountLockAfterFiveAttempts() throws Exception {
        User user = new User("user@example.com", "9876543210", "$2a$12$hash", "User",
                User.Role.ROLE_CUSTOMER, User.AccountStatus.ACTIVE);
        user.setFailedLoginCount(4);

        when(request.getParameter("username")).thenReturn("user@example.com");
        when(request.getContextPath()).thenReturn("");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        failureHandler.onAuthenticationFailure(request, response, new BadCredentialsException("Bad credentials"));

        assertEquals(5, user.getFailedLoginCount());
        assertEquals(User.AccountStatus.LOCKED, user.getAccountStatus());
        assertNotNull(user.getLockedUntil());
        assertTrue(user.getLockedUntil().isAfter(LocalDateTime.now()));
        verify(userRepository).save(user);
    }
}
