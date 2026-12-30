package com.flightapp.flightapp.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@Slf4j
public class EmbeddingService {
    private static final int DIM = 768;
    private final JdbcTemplate jdbcTemplate;

    public EmbeddingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Generates a deterministic L2-normalized 768-dim semantic bag-of-tokens & char-ngram vector.
     * Works natively with PostgreSQL pgvector (<=> cosine distance) with zero external API keys.
     */
    public String toVectorLiteral(String text) {
        float[] vec = new float[DIM];
        if (text != null && !text.isBlank()) {
            String clean = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
            String[] words = clean.split("\\s+");
            for (String w : words) {
                if (w.length() < 2) continue;
                addFeature(vec, "w:" + w, 2.0f);
                if (w.length() >= 4) {
                    for (int i = 0; i <= w.length() - 3; i++) {
                        addFeature(vec, "g:" + w.substring(i, i + 3), 0.7f);
                    }
                }
            }
            // Domain synonym expansion for mood-based travel search
            expandSynonyms(vec, clean);
        }
        double norm = 0;
        for (float v : vec) norm += v * v;
        if (norm > 0) {
            float inv = (float) (1.0 / Math.sqrt(norm));
            for (int i = 0; i < DIM; i++) vec[i] *= inv;
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < DIM; i++) {
            if (i > 0) sb.append(',');
            sb.append(String.format(Locale.ROOT, "%.5f", vec[i]));
        }
        return sb.append(']').toString();
    }

    public void populateMissingEmbeddings() {
        List<Map<String, Object>> dests = jdbcTemplate.queryForList(
            "SELECT id, name, region, vibe_tags, description FROM destinations WHERE embedding IS NULL");
        for (var row : dests) {
            String text = row.get("name") + " " + row.get("region") + " " + row.get("vibe_tags") + " " + row.get("description");
            jdbcTemplate.update("UPDATE destinations SET embedding = CAST(? AS vector) WHERE id = ?",
                toVectorLiteral(text), row.get("id"));
        }

        List<Map<String, Object>> policies = jdbcTemplate.queryForList(
            "SELECT id, title, content FROM policy_chunks WHERE embedding IS NULL");
        for (var row : policies) {
            String text = row.get("title") + " " + row.get("content");
            jdbcTemplate.update("UPDATE policy_chunks SET embedding = CAST(? AS vector) WHERE id = ?",
                toVectorLiteral(text), row.get("id"));
        }
    }

    public Map<String, Double> semanticDestinationScores(String queryText) {
        String vec = toVectorLiteral(queryText);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT airport_code, 1 - (embedding <=> CAST(? AS vector)) AS score FROM destinations WHERE embedding IS NOT NULL ORDER BY embedding <=> CAST(? AS vector) LIMIT 12",
            vec, vec);
        Map<String, Double> out = new LinkedHashMap<>();
        for (var r : rows) {
            double score = r.get("score") instanceof Number n ? n.doubleValue() : 0.0;
            out.put((String) r.get("airport_code"), Math.max(0.0, score));
        }
        return out;
    }

    public List<PolicyMatch> searchPolicies(String queryText, int topK) {
        String vec = toVectorLiteral(queryText);
        return jdbcTemplate.query(
            "SELECT source_doc, section_ref, title, content, 1 - (embedding <=> CAST(? AS vector)) AS score FROM policy_chunks WHERE embedding IS NOT NULL ORDER BY embedding <=> CAST(? AS vector) LIMIT ?",
            (rs, idx) -> new PolicyMatch(rs.getString("source_doc"), rs.getString("section_ref"),
                rs.getString("title"), rs.getString("content"), rs.getDouble("score")),
            vec, vec, topK);
    }

    private void addFeature(float[] vec, String token, float weight) {
        int h = token.hashCode();
        int idx = Math.floorMod(h, DIM);
        float sign = ((h >>> 31) == 0) ? 1.0f : -1.0f;
        vec[idx] += sign * weight;
    }

    private void expandSynonyms(float[] vec, String text) {
        Map<String, List<String>> syns = Map.of(
            "beach", List.of("beaches", "coast", "sea", "sunset", "relaxed", "goa"),
            "mountain", List.of("hills", "himalayas", "nature", "darjeeling", "sikkim", "shimla"),
            "hill", List.of("hills", "mountain", "tea", "nature", "darjeeling"),
            "party", List.of("nightlife", "friends", "cruise", "brewery"),
            "history", List.of("heritage", "fort", "palace", "temple", "culture"),
            "refund", List.of("cancel", "cancellation", "money", "wallet", "fee"),
            "bag", List.of("baggage", "luggage", "cabin", "checkin", "kg", "battery")
        );
        for (var e : syns.entrySet()) {
            if (text.contains(e.getKey())) {
                for (String s : e.getValue()) addFeature(vec, "w:" + s, 1.5f);
            }
        }
    }

    public record PolicyMatch(String sourceDoc, String sectionRef, String title, String content, double score) {}
}
