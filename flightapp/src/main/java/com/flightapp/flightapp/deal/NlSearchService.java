package com.flightapp.flightapp.deal;

import com.flightapp.flightapp.ai.EmbeddingService;
import com.flightapp.flightapp.ai.LlmClient;
import com.flightapp.flightapp.airport.Airport;
import com.flightapp.flightapp.airport.AirportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class NlSearchService {
    private final DealService dealService;
    private final AirportRepository airportRepository;
    private final EmbeddingService embeddingService;
    private final LlmClient llmClient;

    public DealDtos.NlSearchResponse searchNaturalLanguage(String rawQuery) {
        String q = rawQuery.trim();
        String lower = q.toLowerCase(Locale.ROOT);
        String source = "RULE_AND_PGVECTOR";

        // Attempt optional LLM extraction first; gracefully fall back to deterministic + pgvector
        ParsedFilter filter = tryLlmParse(q).orElse(null);
        if (filter != null) {
            source = "LLM_STRUCTURED";
        } else {
            filter = parseDeterministic(lower);
        }

        var page = dealService.searchDeals(
            filter.from(), filter.to(), filter.maxPrice(), filter.maxStops(),
            filter.airline(), null, filter.timeBand(), filter.sortBy(), 0, 24);

        List<DealDtos.DealDto> deals = new ArrayList<>(page.content());

        // If user described a vibe/mood without explicit destination (e.g. "quiet beach trip under 6k"),
        // rank matching deals using PostgreSQL pgvector cosine similarity!
        if (filter.to() == null && containsVibeIntent(lower)) {
            Map<String, Double> semScores = embeddingService.semanticDestinationScores(q);
            deals.sort(Comparator.comparingDouble(
                (DealDtos.DealDto d) -> semScores.getOrDefault(d.arrivalCode(), 0.0)).reversed()
                .thenComparing(DealDtos.DealDto::price));
        }

        String summary = buildSummary(filter, deals.size());
        return new DealDtos.NlSearchResponse(summary, filter.from(), filter.to(),
            filter.maxPrice(), filter.maxStops(), filter.sortBy(), source, deals);
    }

    private Optional<ParsedFilter> tryLlmParse(String query) {
        if (!llmClient.isExternalConfigured()) return Optional.empty();
        String sys = "Extract flight search filters as single-line pipe format: FROM|TO|MAX_PRICE|MAX_STOPS|TIME_BAND|SORT. Use empty string if unknown. Valid IATA codes: CCU,DEL,BOM,BLR,GOI,HYD,MAA,JAI,COK,GAU,IXB,IXC. TIME_BAND: MORNING,AFTERNOON,EVENING,REDEYE. SORT: price,duration,expiry.";
        return llmClient.completeCached("nlsearch", sys, query, 60).map(resp -> {
            String line = resp.trim().split("\\R")[0].replace("`", "");
            String[] p = line.split("\\|", -1);
            if (p.length < 6) return null;
            return new ParsedFilter(
                blankNull(p[0].toUpperCase()), blankNull(p[1].toUpperCase()),
                parseDecimal(p[2]), parseInt(p[3]), null, blankNull(p[4].toUpperCase()),
                p[5].isBlank() ? "price" : p[5].trim().toLowerCase()
            );
        });
    }

    private ParsedFilter parseDeterministic(String lower) {
        String from = null;
        String to = null;
        List<Airport> airports = airportRepository.findAll();

        // Detect "from X to Y" or "X to Y"
        List<MatchHit> hits = new ArrayList<>();
        for (Airport a : airports) {
            List<String> keys = new ArrayList<>();
            keys.add(a.getCode().toLowerCase(Locale.ROOT));
            keys.add(a.getCity().toLowerCase(Locale.ROOT));
            if (a.getAliases() != null && !a.getAliases().isBlank()) {
                for (String alias : a.getAliases().split("\\s+")) {
                    if (alias.length() >= 4) keys.add(alias.toLowerCase(Locale.ROOT));
                }
            }
            for (String k : keys) {
                Pattern pat = Pattern.compile("\\b" + Pattern.quote(k) + "\\b");
                Matcher m = pat.matcher(lower);
                if (m.find()) {
                    hits.add(new MatchHit(a.getCode(), m.start()));
                    break;
                }
            }
        }
        hits.sort(Comparator.comparingInt(MatchHit::index));
        List<String> orderedCodes = hits.stream().map(MatchHit::code).distinct().toList();
        if (orderedCodes.size() >= 2) {
            from = orderedCodes.get(0);
            to = orderedCodes.get(1);
        } else if (orderedCodes.size() == 1) {
            if (lower.contains("from " + orderedCodes.get(0).toLowerCase(Locale.ROOT)) || lower.startsWith("from ")) {
                from = orderedCodes.get(0);
            } else {
                to = orderedCodes.get(0);
            }
        }

        BigDecimal maxPrice = null;
        Matcher priceMatcher = Pattern.compile("(?:under|below|max|less than|within|<=?)\\s*(?:₹|rs\\.?|inr)?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(k)?").matcher(lower);
        if (priceMatcher.find()) {
            double val = Double.parseDouble(priceMatcher.group(1));
            if ("k".equals(priceMatcher.group(2))) val *= 1000;
            maxPrice = BigDecimal.valueOf(val);
        }

        Integer maxStops = (lower.contains("non-stop") || lower.contains("nonstop") || lower.contains("direct")) ? 0 : null;
        String timeBand = lower.contains("morning") ? "MORNING"
            : lower.contains("afternoon") ? "AFTERNOON"
            : lower.contains("evening") ? "EVENING"
            : (lower.contains("night") || lower.contains("red eye") || lower.contains("redeye")) ? "REDEYE"
            : null;
        String sortBy = (lower.contains("fastest") || lower.contains("shortest")) ? "duration"
            : (lower.contains("expir") || lower.contains("soon")) ? "expiry"
            : "price";
        String airline = lower.contains("indigo") ? "6E"
            : lower.contains("akasa") ? "QP"
            : lower.contains("air india express") ? "IX"
            : lower.contains("air india") ? "AI"
            : lower.contains("vistara") ? "UK" : null;

        return new ParsedFilter(from, to, maxPrice, maxStops, airline, timeBand, sortBy);
    }

    private boolean containsVibeIntent(String lower) {
        return lower.matches(".*\\b(beach|beaches|hill|hills|mountain|heritage|food|party|nightlife|quiet|relaxed|culture|nature|weekend|romantic|fort|backwater)\\b.*");
    }

    private String buildSummary(ParsedFilter f, int count) {
        List<String> parts = new ArrayList<>();
        if (f.from() != null) parts.add("from " + f.from());
        if (f.to() != null) parts.add("to " + f.to());
        if (f.maxPrice() != null) parts.add("under ₹" + f.maxPrice().intValue());
        if (f.maxStops() != null && f.maxStops() == 0) parts.add("non-stop");
        if (f.timeBand() != null) parts.add(f.timeBand().toLowerCase(Locale.ROOT));
        String criteria = parts.isEmpty() ? "all active deals" : String.join(", ", parts);
        return "Found " + count + " deal" + (count == 1 ? "" : "s") + " (" + criteria + ").";
    }

    private String blankNull(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }
    private BigDecimal parseDecimal(String s) {
        try { return (s == null || s.isBlank()) ? null : new BigDecimal(s.trim()); } catch (Exception e) { return null; }
    }
    private Integer parseInt(String s) {
        try { return (s == null || s.isBlank()) ? null : Integer.parseInt(s.trim()); } catch (Exception e) { return null; }
    }

    private record MatchHit(String code, int index) {}
    private record ParsedFilter(String from, String to, BigDecimal maxPrice, Integer maxStops, String airline, String timeBand, String sortBy) {}
}
