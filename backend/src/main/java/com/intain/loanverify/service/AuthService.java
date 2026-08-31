package com.intain.loanverify.service;

import com.intain.loanverify.dto.auth.LoginRequest;
import com.intain.loanverify.dto.auth.LoginResponse;
import com.intain.loanverify.dto.auth.UserSummary;
import com.intain.loanverify.entity.User;
import com.intain.loanverify.exception.InvalidCredentialsException;
import com.intain.loanverify.repository.UserRepository;
import com.intain.loanverify.security.JwtService;
import com.intain.loanverify.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new InvalidCredentialsException("This account has been deactivated");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return LoginResponse.of(token, UserSummary.from(user));
    }

    @Transactional(readOnly = true)
    public UserSummary currentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Session user no longer exists"));
        return UserSummary.from(user);
    }
}
