package com.flightapp.flightapp.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Slf4j
public class LlmClient {
    private final String provider;
    private final String apiKey;
    private final String model;
    private final JdbcTemplate jdbcTemplate;
    private final RestClient restClient;

    public LlmClient(
        @Value("${app.llm.provider:none}") String provider,
        @Value("${app.llm.api-key:}") String apiKey,
        @Value("${app.llm.model:}") String model,
        JdbcTemplate jdbcTemplate
    ) {
        this.provider = provider != null ? provider.trim().toLowerCase(Locale.ROOT) : "none";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null ? model.trim() : "";
        this.jdbcTemplate = jdbcTemplate;
        this.restClient = RestClient.builder().build();
    }

    public boolean isExternalConfigured() {
        return !apiKey.isEmpty() && ("gemini".equals(provider) || "openai".equals(provider));
    }

    /**
     * Calls Gemini/OpenAI with Postgres caching and strict fallback on timeout or unconfigured key.
     */
    public Optional<String> completeCached(String cacheKeySeed, String systemPrompt, String userPrompt, int ttlMinutes) {
        if (!isExternalConfigured()) return Optional.empty();
        String key = sha256(provider + ":" + cacheKeySeed + ":" + userPrompt);
        List<String> cached = jdbcTemplate.query(
            "SELECT response_text FROM ai_cache WHERE cache_key = ? AND expires_at > NOW()",
            (rs, i) -> rs.getString(1), key);
        if (!cached.isEmpty()) return Optional.of(cached.get(0));

        try {
            String text = "gemini".equals(provider)
                ? callGemini(systemPrompt, userPrompt)
                : callOpenAi(systemPrompt, userPrompt);
            if (text != null && !text.isBlank()) {
                Instant exp = Instant.now().plus(ttlMinutes, ChronoUnit.MINUTES);
                jdbcTemplate.update(
                    "INSERT INTO ai_cache (cache_key, response_text, expires_at) VALUES (?, ?, ?) ON CONFLICT (cache_key) DO UPDATE SET response_text = EXCLUDED.response_text, expires_at = EXCLUDED.expires_at",
                    key, text, Timestamp.from(exp));
                return Optional.of(text);
            }
        } catch (Exception ex) {
            log.warn("LLM call failed ({}), falling back to deterministic logic: {}", provider, ex.getMessage());
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String systemPrompt, String userPrompt) {
        String m = model.isEmpty() ? "gemini-2.0-flash" : model;
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + m + ":generateContent?key=" + apiKey;
        Map<String, Object> body = Map.of(
            "contents", List.of(Map.of("parts", List.of(Map.of("text", systemPrompt + "\n\n" + userPrompt))))
        );
        Map<String, Object> res = restClient.post().uri(url)
            .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
        if (res == null) return null;
        var candidates = (List<Map<String, Object>>) res.get("candidates");
        if (candidates == null || candidates.isEmpty()) return null;
        var content = (Map<String, Object>) candidates.get(0).get("content");
        var parts = (List<Map<String, Object>>) content.get("parts");
        return parts != null && !parts.isEmpty() ? String.valueOf(parts.get(0).get("text")) : null;
    }

    @SuppressWarnings("unchecked")
    private String callOpenAi(String systemPrompt, String userPrompt) {
        String m = model.isEmpty() ? "gpt-4o-mini" : model;
        Map<String, Object> body = Map.of(
            "model", m,
            "messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
            ),
            "temperature", 0.3
        );
        Map<String, Object> res = restClient.post().uri("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer " + apiKey)
            .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
        if (res == null) return null;
        var choices = (List<Map<String, Object>>) res.get("choices");
        if (choices == null || choices.isEmpty()) return null;
        var message = (Map<String, Object>) choices.get(0).get("message");
        return message != null ? String.valueOf(message.get("content")) : null;
    }

    private String sha256(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }
}
