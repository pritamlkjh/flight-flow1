package com.flightapp.flightapp.security;

import com.flightapp.flightapp.common.BusinessRuleException;
import io.jsonwebtoken.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigInteger;
import java.security.Key;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class GoogleTokenVerifier {
    private static final String GOOGLE_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");
    private static final Duration CACHE_TTL = Duration.ofHours(1);
    private static final Duration FORCED_REFRESH_COOLDOWN = Duration.ofSeconds(30);

    private final String clientId;
    private final RestClient restClient;
    private final Map<String, PublicKey> keyCache = new ConcurrentHashMap<>();
    private volatile Instant cacheLoadedAt = Instant.EPOCH;
    private volatile Instant lastForcedRefreshAt = Instant.EPOCH;

    public GoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        this.clientId = clientId != null ? clientId.trim() : "";
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return !clientId.isEmpty();
    }

    public GoogleUserInfo verify(String idToken) {
        if (!isConfigured()) {
            throw new BusinessRuleException("GOOGLE_AUTH_DISABLED", "Sign in with Google is not configured on this server.");
        }
        return verifyWithKeyLookup(idToken, this::resolveGoogleKey);
    }

    GoogleUserInfo verifyWithKeyLookup(String idToken, KeyResolver resolver) {
        if (idToken == null || idToken.isBlank()) {
            throw new BadCredentialsException("Missing Google ID token.");
        }
        try {
            Claims claims = Jwts.parser()
                .clockSkewSeconds(60)
                .keyLocator(new LocatorAdapter<Key>() {
                    @Override
                    protected Key locate(ProtectedHeader header) {
                        String kid = header.getKeyId();
                        PublicKey key = resolver.resolve(kid);
                        if (key == null) {
                            throw new JwtException("Unknown Google signing key id: " + kid);
                        }
                        return key;
                    }
                })
                .build()
                .parseSignedClaims(idToken)
                .getPayload();

            String issuer = claims.getIssuer();
            if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
                throw new BadCredentialsException("Invalid Google token issuer.");
            }

            Set<String> audience = claims.getAudience();
            if (audience == null || !audience.contains(clientId)) {
                throw new BadCredentialsException("Google token audience mismatch.");
            }

            Object verifiedClaim = claims.get("email_verified");
            boolean emailVerified = Boolean.TRUE.equals(verifiedClaim) || "true".equalsIgnoreCase(String.valueOf(verifiedClaim));
            if (!emailVerified) {
                throw new BadCredentialsException("Google account email is not verified.");
            }

            String sub = claims.getSubject();
            String email = claims.get("email", String.class);
            if (sub == null || sub.isBlank() || email == null || email.isBlank()) {
                throw new BadCredentialsException("Google token is missing required identity claims.");
            }

            String name = claims.get("name", String.class);
            if (name == null || name.isBlank()) {
                name = email.split("@")[0];
            }
            name = name.trim();
            if (name.length() > 120) {
                name = name.substring(0, 120);
            }
            String picture = claims.get("picture", String.class);
            if (picture != null && picture.length() > 500) {
                picture = null;
            }
            return new GoogleUserInfo(sub, email.trim().toLowerCase(Locale.ROOT), name, picture);
        } catch (BadCredentialsException ex) {
            throw ex;
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Google ID token verification failed: {}", ex.getMessage());
            throw new BadCredentialsException("Invalid or expired Google ID token.");
        }
    }

    private PublicKey resolveGoogleKey(String kid) {
        if (kid == null || kid.isBlank()) return null;
        Instant now = Instant.now();
        if (now.isAfter(cacheLoadedAt.plus(CACHE_TTL)) || keyCache.isEmpty()) {
            refreshJwks();
        }
        PublicKey key = keyCache.get(kid);
        if (key == null && now.isAfter(lastForcedRefreshAt.plus(FORCED_REFRESH_COOLDOWN))) {
            // Rate-limited refresh on unseen kid to support key rotation without JWKS spam
            lastForcedRefreshAt = now;
            refreshJwks();
            key = keyCache.get(kid);
        }
        return key;
    }

    @SuppressWarnings("unchecked")
    private synchronized void refreshJwks() {
        try {
            Map<String, Object> jwks = restClient.get().uri(GOOGLE_JWKS_URL).retrieve().body(Map.class);
            if (jwks == null || !(jwks.get("keys") instanceof List<?> keys)) {
                log.warn("Google JWKS response missing keys array");
                return;
            }
            Map<String, PublicKey> fresh = new HashMap<>();
            KeyFactory kf = KeyFactory.getInstance("RSA");
            for (Object entry : keys) {
                if (!(entry instanceof Map<?, ?> map)) continue;
                String kty = Objects.toString(map.get("kty"), "");
                String kid = Objects.toString(map.get("kid"), "");
                String n = Objects.toString(map.get("n"), "");
                String e = Objects.toString(map.get("e"), "");
                if (!"RSA".equals(kty) || kid.isEmpty() || n.isEmpty() || e.isEmpty()) continue;
                BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(n));
                BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(e));
                fresh.put(kid, kf.generatePublic(new RSAPublicKeySpec(modulus, exponent)));
            }
            if (!fresh.isEmpty()) {
                keyCache.clear();
                keyCache.putAll(fresh);
                cacheLoadedAt = Instant.now();
            }
        } catch (Exception ex) {
            log.error("Failed to fetch Google JWKS keys: {}", ex.getMessage());
        }
    }

    @FunctionalInterface
    interface KeyResolver {
        PublicKey resolve(String kid);
    }

    public record GoogleUserInfo(String sub, String email, String name, String pictureUrl) {}
}
