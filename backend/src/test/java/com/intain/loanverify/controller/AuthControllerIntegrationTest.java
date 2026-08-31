package com.intain.loanverify.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intain.loanverify.entity.User;
import com.intain.loanverify.entity.enums.UserRole;
import com.intain.loanverify.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void seedUser() {
        if (userRepository.findByEmail("reviewer@example.com").isEmpty()) {
            userRepository.save(User.builder()
                    .email("reviewer@example.com")
                    .passwordHash(passwordEncoder.encode("Password123!"))
                    .fullName("Test Reviewer")
                    .role(UserRole.REVIEWER)
                    .isActive(true)
                    .build());
        }
    }

    @Test
    void login_succeeds_withCorrectCredentials() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload("reviewer@example.com", "Password123!"));

        mockMvc.perform(post("/api/auth/login").contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("REVIEWER"));
    }

    @Test
    void login_fails_withWrongPassword() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload("reviewer@example.com", "wrong-password"));

        mockMvc.perform(post("/api/auth/login").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_rejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/loans"))
                .andExpect(status().isUnauthorized());
    }

    private record LoginPayload(String email, String password) {}
}
