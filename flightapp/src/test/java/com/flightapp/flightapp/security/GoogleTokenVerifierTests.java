package com.flightapp.flightapp.security;

import com.flightapp.flightapp.common.BusinessRuleException;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class GoogleTokenVerifierTests {
    private static final String CLIENT_ID = "123456-test.apps.googleusercontent.com";
    private static KeyPair rsaPair;
    private static KeyPair otherRsaPair;

    @BeforeAll
    static void initKeys() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        rsaPair = gen.generateKeyPair();
        otherRsaPair = gen.generateKeyPair();
    }

    private String signToken(KeyPair pair, String issuer, String audience, boolean emailVerified, Instant exp) {
        return Jwts.builder()
            .header().keyId("test-kid-1").and()
            .issuer(issuer)
            .audience().add(audience).and()
            .subject("google-sub-999")
            .claim("email", "Traveler@Example.com")
            .claim("email_verified", emailVerified)
            .claim("name", "Pritam Traveler")
            .claim("picture", "https://lh3.googleusercontent.com/a/sample")
            .issuedAt(Date.from(Instant.now().minus(1, ChronoUnit.MINUTES)))
            .expiration(Date.from(exp))
            .signWith(pair.getPrivate(), Jwts.SIG.RS256)
            .compact();
    }

    @Test
    void rejectsWhenUnconfigured() {
        GoogleTokenVerifier verifier = new GoogleTokenVerifier("");
        assertFalse(verifier.isConfigured());
        assertThrows(BusinessRuleException.class, () -> verifier.verify("dummy"));
    }

    @Test
    void verifiesValidGoogleIdToken() {
        GoogleTokenVerifier verifier = new GoogleTokenVerifier(CLIENT_ID);
        String jwt = signToken(rsaPair, "https://accounts.google.com", CLIENT_ID, true, Instant.now().plus(10, ChronoUnit.MINUTES));

        var info = verifier.verifyWithKeyLookup(jwt, kid -> "test-kid-1".equals(kid) ? rsaPair.getPublic() : null);
        assertEquals("google-sub-999", info.sub());
        assertEquals("traveler@example.com", info.email());
        assertEquals("Pritam Traveler", info.name());
        assertEquals("https://lh3.googleusercontent.com/a/sample", info.pictureUrl());
    }

    @Test
    void rejectsWrongAudienceIssuerUnverifiedExpiredAndBadSignature() {
        GoogleTokenVerifier verifier = new GoogleTokenVerifier(CLIENT_ID);
        GoogleTokenVerifier.KeyResolver resolver = kid -> rsaPair.getPublic();

        String wrongAud = signToken(rsaPair, "https://accounts.google.com", "wrong-client-id", true, Instant.now().plus(10, ChronoUnit.MINUTES));
        assertThrows(BadCredentialsException.class, () -> verifier.verifyWithKeyLookup(wrongAud, resolver));

        String wrongIss = signToken(rsaPair, "https://evil.example.com", CLIENT_ID, true, Instant.now().plus(10, ChronoUnit.MINUTES));
        assertThrows(BadCredentialsException.class, () -> verifier.verifyWithKeyLookup(wrongIss, resolver));

        String unverified = signToken(rsaPair, "https://accounts.google.com", CLIENT_ID, false, Instant.now().plus(10, ChronoUnit.MINUTES));
        assertThrows(BadCredentialsException.class, () -> verifier.verifyWithKeyLookup(unverified, resolver));

        String expired = signToken(rsaPair, "https://accounts.google.com", CLIENT_ID, true, Instant.now().minus(5, ChronoUnit.MINUTES));
        assertThrows(BadCredentialsException.class, () -> verifier.verifyWithKeyLookup(expired, resolver));

        String badSig = signToken(otherRsaPair, "https://accounts.google.com", CLIENT_ID, true, Instant.now().plus(10, ChronoUnit.MINUTES));
        assertThrows(BadCredentialsException.class, () -> verifier.verifyWithKeyLookup(badSig, resolver));
    }

    @Test
    void allowsMinorClockSkewAndTruncatesLongNames() {
        GoogleTokenVerifier verifier = new GoogleTokenVerifier(CLIENT_ID);
        String longName = "A".repeat(160);
        String jwt = Jwts.builder()
            .header().keyId("test-kid-1").and()
            .issuer("https://accounts.google.com")
            .audience().add(CLIENT_ID).and()
            .subject("google-sub-skew")
            .claim("email", "skew@example.com")
            .claim("email_verified", true)
            .claim("name", longName)
            .issuedAt(Date.from(Instant.now().minus(5, ChronoUnit.MINUTES)))
            .expiration(Date.from(Instant.now().minus(20, ChronoUnit.SECONDS)))
            .signWith(rsaPair.getPrivate(), Jwts.SIG.RS256)
            .compact();

        var info = verifier.verifyWithKeyLookup(jwt, kid -> rsaPair.getPublic());
        assertEquals(120, info.name().length());
    }
}
