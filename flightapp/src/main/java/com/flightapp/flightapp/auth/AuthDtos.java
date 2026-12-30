package com.flightapp.flightapp.auth;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class AuthDtos {
    public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email @Size(max = 180) String email,
        @Pattern(regexp = "^$|^[+]?[0-9\\s-]{10,16}$", message = "Enter a valid phone number") String phone,
        @NotBlank @Size(min = 6, max = 100) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record DemoLoginRequest(@NotBlank String role) {}

    public record GoogleLoginRequest(@NotBlank String idToken) {}

    public record UserDto(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        BigDecimal walletBalance,
        int loyaltyPoints,
        String loyaltyTier,
        boolean demoAccount,
        String authProvider,
        String avatarUrl
    ) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getWalletBalance(), u.getLoyaltyPoints(), u.getLoyaltyTier(),
                u.isDemoAccount(), u.getAuthProvider(), u.getAvatarUrl());
        }
    }

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserDto user
    ) {}

    public record PreferencesRequest(
        @NotBlank @Size(min = 3, max = 3) String homeAirportCode,
        @NotNull @DecimalMin("500") BigDecimal minBudget,
        @NotNull @DecimalMin("1000") BigDecimal maxBudget,
        @NotNull List<String> preferredVibes,
        String preferredCabin,
        boolean directOnly
    ) {}

    public record PreferencesDto(
        String homeAirportCode,
        BigDecimal minBudget,
        BigDecimal maxBudget,
        List<String> preferredVibes,
        String preferredCabin,
        boolean directOnly,
        boolean onboardingCompleted
    ) {
        public static PreferencesDto from(UserPreference p) {
            List<String> vibes = p.getPreferredVibes() == null || p.getPreferredVibes().isBlank()
                ? List.of() : List.of(p.getPreferredVibes().split(","));
            return new PreferencesDto(p.getHomeAirportCode(), p.getMinBudget(), p.getMaxBudget(),
                vibes, p.getPreferredCabin(), p.isDirectOnly(), p.isOnboardingCompleted());
        }
    }

    public record SavedTravelerRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank String passengerType,
        @Min(0) @Max(110) int age,
        String mealPreference,
        String specialAssistance
    ) {}
}
