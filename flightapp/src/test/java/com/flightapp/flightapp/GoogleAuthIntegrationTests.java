package com.flightapp.flightapp;

import com.flightapp.flightapp.auth.Role;
import com.flightapp.flightapp.auth.User;
import com.flightapp.flightapp.auth.UserRepository;
import com.flightapp.flightapp.security.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo.enabled=true")
@AutoConfigureMockMvc
class GoogleAuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @Test
    void googleLoginCreatesUserReusesAccountAndBlocksDemoLink() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "google-" + suffix + "@example.com";
        String sub = "g-sub-" + suffix;

        when(googleTokenVerifier.isConfigured()).thenReturn(true);
        when(googleTokenVerifier.verify("valid-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUserInfo(sub, email, "Google Flyer", "https://example.com/pic.png"));
        when(googleTokenVerifier.verify("demo-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUserInfo("g-demo-sub", "demo-user@flightflow.in", "Hijack Demo", null));

        // First sign-in creates a ROLE_USER account with GOOGLE provider and ₹1,000 welcome credit
        mockMvc.perform(post("/api/v1/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"valid-token\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isString())
            .andExpect(jsonPath("$.user.email").value(email))
            .andExpect(jsonPath("$.user.role").value("USER"))
            .andExpect(jsonPath("$.user.authProvider").value("GOOGLE"))
            .andExpect(jsonPath("$.user.avatarUrl").value("https://example.com/pic.png"));

        User created = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(Role.USER, created.getRole());
        assertEquals(sub, created.getGoogleSub());

        // Second sign-in reuses the exact same account ID
        mockMvc.perform(post("/api/v1/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"valid-token\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.id").value(created.getId()));

        // Password login gives friendly guidance for Google-only account
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"WrongPassword123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("USE_GOOGLE_SIGNIN"));

        // Demo sandbox account cannot be linked via Google
        mockMvc.perform(post("/api/v1/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"demo-token\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("DEMO_ACCOUNT_LINK_BLOCKED"));

        // Status reflects configured Google auth
        mockMvc.perform(get("/api/v1/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.googleAuthEnabled").value(true));

        userRepository.delete(created);
    }

    @Test
    void googleLoginLinksExistingLocalAccountWithoutChangingRole() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "local-" + suffix + "@example.com";
        String sub = "g-link-" + suffix;

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Local User\",\"email\":\"" + email + "\",\"phone\":\"+919999888877\",\"password\":\"Secret123\"}"))
            .andExpect(status().isCreated());

        when(googleTokenVerifier.verify("link-token"))
            .thenReturn(new GoogleTokenVerifier.GoogleUserInfo(sub, email, "Local User", "https://example.com/linked.png"));

        mockMvc.perform(post("/api/v1/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"link-token\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value(email))
            .andExpect(jsonPath("$.user.avatarUrl").value("https://example.com/linked.png"));

        User linked = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(sub, linked.getGoogleSub());
        assertEquals(Role.USER, linked.getRole());

        userRepository.delete(linked);
    }
}
