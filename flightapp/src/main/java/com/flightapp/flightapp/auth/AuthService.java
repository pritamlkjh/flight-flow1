package com.flightapp.flightapp.auth;

import com.flightapp.flightapp.common.BusinessRuleException;
import com.flightapp.flightapp.common.ConflictException;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.security.GoogleTokenVerifier;
import com.flightapp.flightapp.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final SavedTravelerRepository savedTravelerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final GoogleTokenVerifier googleTokenVerifier;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ConflictException("EMAIL_EXISTS", "An account with this email already exists.");
        }
        User user = User.builder()
            .fullName(req.fullName().trim())
            .email(req.email().trim().toLowerCase())
            .phone(req.phone() != null ? req.phone().trim() : null)
            .passwordHash(passwordEncoder.encode(req.password()))
            .role(Role.USER)
            .authProvider("LOCAL")
            .walletBalance(new BigDecimal("1000.00"))
            .loyaltyPoints(100)
            .build();
        user = userRepository.save(user);
        preferenceRepository.save(UserPreference.builder().userId(user.getId()).build());
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!demoEnabled && user.isDemoAccount()) {
            throw new BusinessRuleException("DEMO_DISABLED", "Demo accounts are disabled in this environment.");
        }
        if ("GOOGLE".equalsIgnoreCase(user.getAuthProvider())) {
            throw new BusinessRuleException("USE_GOOGLE_SIGNIN", "This account uses Sign in with Google. Please continue with Google.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse googleLogin(String idToken) {
        GoogleTokenVerifier.GoogleUserInfo info = googleTokenVerifier.verify(idToken);

        User user = userRepository.findByGoogleSub(info.sub()).orElse(null);
        if (user == null) {
            User byEmail = userRepository.findByEmailIgnoreCase(info.email()).orElse(null);
            if (byEmail != null) {
                if (byEmail.isDemoAccount()) {
                    throw new BusinessRuleException("DEMO_ACCOUNT_LINK_BLOCKED", "Google sign-in cannot be linked to a demo sandbox account.");
                }
                if (byEmail.getGoogleSub() != null && !byEmail.getGoogleSub().equals(info.sub())) {
                    throw new ConflictException("GOOGLE_ACCOUNT_MISMATCH", "This email is already linked to a different Google account.");
                }
                byEmail.setGoogleSub(info.sub());
                if (info.pictureUrl() != null) byEmail.setAvatarUrl(info.pictureUrl());
                byEmail.setUpdatedAt(Instant.now());
                user = userRepository.save(byEmail);
            } else {
                String safeName = info.name() != null && info.name().length() > 120
                    ? info.name().substring(0, 120)
                    : info.name();
                user = userRepository.save(User.builder()
                    .fullName(safeName)
                    .email(info.email())
                    .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .role(Role.USER)
                    .authProvider("GOOGLE")
                    .googleSub(info.sub())
                    .avatarUrl(info.pictureUrl())
                    .walletBalance(new BigDecimal("1000.00"))
                    .loyaltyPoints(100)
                    .build());
                preferenceRepository.save(UserPreference.builder().userId(user.getId()).build());
            }
        } else if (info.pictureUrl() != null && !info.pictureUrl().equals(user.getAvatarUrl())) {
            user.setAvatarUrl(info.pictureUrl());
            user.setUpdatedAt(Instant.now());
            user = userRepository.save(user);
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse demoLogin(String roleInput) {
        if (!demoEnabled) {
            throw new BusinessRuleException("DEMO_DISABLED", "Demo login is disabled in this environment.");
        }
        String email = "ADMIN".equalsIgnoreCase(roleInput) ? "demo-admin@flightflow.in" : "demo-user@flightflow.in";
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("Demo account not seeded."));
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(String rawToken) {
        String hash = jwtService.hashToken(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Refresh token expired or revoked");
        }
        existing.setRevoked(true);
        refreshTokenRepository.save(existing);
        return issueTokens(existing.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        refreshTokenRepository.findByTokenHash(jwtService.hashToken(rawToken))
            .ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
    }

    public AuthDtos.UserDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AuthDtos.UserDto.from(user);
    }

    public AuthDtos.PreferencesDto getPreferences(Long userId) {
        UserPreference p = preferenceRepository.findById(userId)
            .orElseGet(() -> UserPreference.builder().userId(userId).build());
        return AuthDtos.PreferencesDto.from(p);
    }

    @Transactional
    public AuthDtos.PreferencesDto savePreferences(Long userId, AuthDtos.PreferencesRequest req) {
        if (req.maxBudget().compareTo(req.minBudget()) < 0) {
            throw new BusinessRuleException("INVALID_BUDGET", "Maximum budget must be >= minimum budget.");
        }
        String vibes = req.preferredVibes().stream()
            .map(s -> s.trim().toLowerCase())
            .filter(s -> !s.isBlank())
            .distinct()
            .collect(Collectors.joining(","));
        UserPreference p = preferenceRepository.findById(userId)
            .orElseGet(() -> UserPreference.builder().userId(userId).build());
        p.setHomeAirportCode(req.homeAirportCode().trim().toUpperCase());
        p.setMinBudget(req.minBudget());
        p.setMaxBudget(req.maxBudget());
        p.setPreferredVibes(vibes);
        p.setPreferredCabin(req.preferredCabin() != null ? req.preferredCabin().toUpperCase() : "ECONOMY");
        p.setDirectOnly(req.directOnly());
        p.setOnboardingCompleted(true);
        p.setUpdatedAt(Instant.now());
        return AuthDtos.PreferencesDto.from(preferenceRepository.save(p));
    }

    public List<SavedTraveler> getSavedTravelers(Long userId) {
        return savedTravelerRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public SavedTraveler addSavedTraveler(Long userId, AuthDtos.SavedTravelerRequest req) {
        SavedTraveler st = SavedTraveler.builder()
            .userId(userId)
            .fullName(req.fullName().trim())
            .passengerType(req.passengerType().toUpperCase())
            .age(req.age())
            .mealPreference(req.mealPreference() != null ? req.mealPreference().toUpperCase() : "NONE")
            .specialAssistance(req.specialAssistance())
            .build();
        return savedTravelerRepository.save(st);
    }

    @Transactional
    public void deleteSavedTraveler(Long userId, Long travelerId) {
        SavedTraveler st = savedTravelerRepository.findById(travelerId)
            .orElseThrow(() -> new ResourceNotFoundException("Traveler not found"));
        if (!st.getUserId().equals(userId)) {
            throw new BusinessRuleException("FORBIDDEN", "Not your saved traveler.");
        }
        savedTravelerRepository.delete(st);
    }

    private AuthDtos.AuthResponse issueTokens(User user) {
        String access = jwtService.generateAccessToken(user);
        String rawRefresh = jwtService.generateOpaqueRefreshToken();
        refreshTokenRepository.save(RefreshToken.builder()
            .user(user)
            .tokenHash(jwtService.hashToken(rawRefresh))
            .expiresAt(jwtService.refreshExpiry())
            .build());
        return new AuthDtos.AuthResponse(access, rawRefresh, AuthDtos.UserDto.from(user));
    }
}
