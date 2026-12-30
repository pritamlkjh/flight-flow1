package com.flightapp.flightapp;

import com.flightapp.flightapp.auth.Role;
import com.flightapp.flightapp.auth.User;
import com.flightapp.flightapp.auth.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DemoModeDisabledTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void demoIsDisabledByDefaultAndRealAdminLoginWorks() throws Exception {
        mockMvc.perform(get("/api/v1/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.demoEnabled").value(false));

        mockMvc.perform(post("/api/v1/auth/demo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("DEMO_DISABLED"));

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String demoEmail = "demo-blocked-" + suffix + "@flightflow.in";
        String adminEmail = "real-admin-" + suffix + "@flightflow.in";
        String rawPassword = "StrongAdminPassword@2026";

        User demoUser = userRepository.save(User.builder()
            .fullName("Blocked Demo Admin")
            .email(demoEmail)
            .passwordHash(passwordEncoder.encode(rawPassword))
            .role(Role.ADMIN)
            .walletBalance(BigDecimal.ZERO)
            .loyaltyPoints(0)
            .demoAccount(true)
            .build());

        User realAdmin = userRepository.save(User.builder()
            .fullName("Real Admin")
            .email(adminEmail)
            .passwordHash(passwordEncoder.encode(rawPassword))
            .role(Role.ADMIN)
            .walletBalance(BigDecimal.ZERO)
            .loyaltyPoints(0)
            .demoAccount(false)
            .build());

        try {
            // Password login into a pre-existing demo_account row is blocked when demo mode is off
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + demoEmail + "\",\"password\":\"" + rawPassword + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DEMO_DISABLED"));

            // Real admin login succeeds with email/password and accesses admin analytics
            String body = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + adminEmail + "\",\"password\":\"" + rawPassword + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
            String token = body.split("\"accessToken\":\"")[1].split("\"")[0];

            mockMvc.perform(get("/api/v1/admin/analytics")
                    .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liveDeals").isNumber());
        } finally {
            userRepository.delete(demoUser);
            userRepository.delete(realAdmin);
        }
    }
}
