package com.flightapp.flightapp.admin;

import com.flightapp.flightapp.ai.LlmClient;
import com.flightapp.flightapp.deal.DealStatus;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.security.GoogleTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StatusController {
    private final FlightDealRepository dealRepository;
    private final FeatureFlagRepository featureFlagRepository;
    private final LlmClient llmClient;
    private final GoogleTokenVerifier googleTokenVerifier;

    @Value("${app.payment.provider:sandbox}")
    private String paymentProvider;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @GetMapping("/status")
    public Map<String, Object> status() {
        long liveDeals = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now()).size();
        return Map.of(
            "service", "FlightFlow v2 API",
            "status", "UP",
            "timestamp", Instant.now().toString(),
            "liveDeals", liveDeals,
            "aiMode", llmClient.isExternalConfigured() ? "EXTERNAL_LLM" : "PGVECTOR_FALLBACK",
            "paymentMode", paymentProvider.toUpperCase(),
            "demoEnabled", demoEnabled,
            "googleAuthEnabled", googleTokenVerifier.isConfigured(),
            "flags", featureFlagRepository.findAll()
        );
    }
}
