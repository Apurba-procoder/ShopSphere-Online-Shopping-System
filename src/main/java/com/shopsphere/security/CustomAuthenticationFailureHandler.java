package com.shopsphere.security;

import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class CustomAuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final UserRepository userRepository;

    public CustomAuthenticationFailureHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        String identifier = request.getParameter("username");
        String errorMessage = "Invalid credentials"; // Generic message by default (FR-UM-07)

        if (identifier != null && !identifier.trim().isEmpty()) {
            Optional<User> userOpt = userRepository.findByEmail(identifier)
                    .or(() -> userRepository.findByMobile(identifier));

            if (userOpt.isPresent()) {
                User user = userOpt.get();

                if (user.getAccountStatus() == User.AccountStatus.PENDING_APPROVAL) {
                    errorMessage = "Account is pending administrator approval";
                } else if (user.getAccountStatus() == User.AccountStatus.DISABLED) {
                    errorMessage = "Account has been disabled by administrator";
                } else if (user.getAccountStatus() == User.AccountStatus.LOCKED) {
                    errorMessage = "Account is temporarily locked due to consecutive failed attempts";
                } else if (exception instanceof BadCredentialsException) {
                    // Increment failed count (FR-UM-12)
                    int count = user.getFailedLoginCount() + 1;
                    user.setFailedLoginCount(count);
                    if (count >= 5) {
                        user.setAccountStatus(User.AccountStatus.LOCKED);
                        user.setLockedUntil(LocalDateTime.now().plusMinutes(15));
                        errorMessage = "Account locked for 15 minutes due to 5 failed attempts";
                    } else {
                        errorMessage = "Invalid credentials"; // Still generic
                    }
                    userRepository.save(user);
                }
            }
        }

        String targetUrl = "/login?error=" + URLEncoder.encode(errorMessage, StandardCharsets.UTF_8);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
