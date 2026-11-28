package com.shopsphere.security;

import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        // Authenticate via either email or mobile number (FR-UM-06)
        User user = userRepository.findByEmail(identifier)
                .or(() -> userRepository.findByMobile(identifier))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        // Check lock expiration
        if (user.getAccountStatus() == User.AccountStatus.LOCKED && user.getLockedUntil() != null) {
            if (LocalDateTime.now().isAfter(user.getLockedUntil())) {
                user.setAccountStatus(User.AccountStatus.ACTIVE);
                user.setFailedLoginCount(0);
                user.setLockedUntil(null);
                userRepository.save(user);
            }
        }

        boolean enabled = user.getAccountStatus() == User.AccountStatus.ACTIVE;
        boolean accountNonLocked = user.getAccountStatus() != User.AccountStatus.LOCKED;

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPasswordHash(),
                enabled,
                true,
                true,
                accountNonLocked,
                Collections.singletonList(new SimpleGrantedAuthority(user.getRole().name()))
        );
    }
}
