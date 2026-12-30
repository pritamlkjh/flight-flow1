package com.flightapp.flightapp.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.AuthResponse register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/demo")
    public AuthDtos.AuthResponse demoLogin(@Valid @RequestBody AuthDtos.DemoLoginRequest req) {
        return authService.demoLogin(req.role());
    }

    @PostMapping("/google")
    public AuthDtos.AuthResponse googleLogin(@Valid @RequestBody AuthDtos.GoogleLoginRequest req) {
        return authService.googleLogin(req.idToken());
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest req) {
        return authService.refresh(req.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestBody(required = false) AuthDtos.RefreshRequest req) {
        authService.logout(req != null ? req.refreshToken() : null);
    }
}
