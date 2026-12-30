package com.flightapp.flightapp.ai;

import com.flightapp.flightapp.booking.Booking;
import com.flightapp.flightapp.booking.BookingRepository;
import com.flightapp.flightapp.deal.DealService;
import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class CopilotController {
    private final EmbeddingService embeddingService;
    private final LlmClient llmClient;
    private final BookingRepository bookingRepository;
    private final DealService dealService;

    public record CopilotRequest(@NotBlank @Size(max = 500) String message) {}
    public record Citation(String sourceDoc, String sectionRef, String title) {}
    public record CopilotResponse(String answer, String source, List<Citation> citations) {}

    @PostMapping("/copilot")
    public CopilotResponse ask(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CopilotRequest req
    ) {
        String q = req.message().trim();
        String lower = q.toLowerCase();

        // 1. Retrieve grounded policy chunks via pgvector cosine similarity
        List<EmbeddingService.PolicyMatch> matches = embeddingService.searchPolicies(q, 3);
        List<Citation> citations = matches.stream()
            .filter(m -> m.score() > 0.05)
            .map(m -> new Citation(m.sourceDoc(), m.sectionRef(), m.title()))
            .toList();

        // 2. Read-only booking context strictly scoped to the authenticated user
        StringBuilder bookingCtx = new StringBuilder();
        if (principal != null && (lower.contains("ff-") || lower.contains("booking") || lower.contains("pnr") || lower.contains("ticket") || lower.contains("my flight"))) {
            List<Booking> mine = bookingRepository.findByUserIdOrderByBookedAtDesc(principal.id());
            if (!mine.isEmpty()) {
                for (Booking b : mine.stream().limit(3).toList()) {
                    bookingCtx.append("PNR ").append(b.getPnr())
                        .append(" | status=").append(b.getStatus())
                        .append(" | flightStatus=").append(b.getFlightStatus())
                        .append(" | total=₹").append(b.getTotalAmount())
                        .append(" | extraBag=").append(b.getExtraBaggageKg()).append("kg\n");
                }
            }
        }

        // 3. Optional external LLM synthesis grounded strictly in retrieved context
        if (llmClient.isExternalConfigured()) {
            StringBuilder ctx = new StringBuilder("Policy References:\n");
            for (var m : matches) {
                ctx.append("[").append(m.sourceDoc()).append(" ").append(m.sectionRef()).append("] ").append(m.content()).append("\n");
            }
            if (!bookingCtx.isEmpty()) ctx.append("\nUser Bookings (read-only):\n").append(bookingCtx);
            String sys = "You are FlightFlow Copilot. Answer concisely using ONLY the provided policy references and user booking data. Always cite sections like [FlightFlow Fare Rules §2.2]. Never invent fees or perform changes.";
            Optional<String> llmText = llmClient.completeCached("copilot", sys, ctx + "\nQuestion: " + q, 30);
            if (llmText.isPresent()) {
                return new CopilotResponse(llmText.get(), "LLM_RAG_PGVECTOR", citations);
            }
        }

        // 4. Deterministic grounded response from pgvector matches + live booking lookup
        StringBuilder answer = new StringBuilder();
        if (!bookingCtx.isEmpty()) {
            answer.append("Here are your latest booking details (read-only):\n").append(bookingCtx).append("\n");
        }
        if (!matches.isEmpty() && matches.get(0).score() > 0.05) {
            var top = matches.get(0);
            answer.append(top.content()).append(" [").append(top.sourceDoc()).append(" ").append(top.sectionRef()).append("]");
            if (matches.size() > 1 && matches.get(1).score() > 0.12) {
                var second = matches.get(1);
                answer.append("\n\nRelated: ").append(second.title()).append(" — ")
                    .append(second.content()).append(" [").append(second.sourceDoc()).append(" ").append(second.sectionRef()).append("]");
            }
        } else if (bookingCtx.isEmpty()) {
            answer.append("I can answer questions about cancellations, refunds, baggage limits, special fares (Student/Senior/Armed Forces), delay protection, or your own bookings once signed in.");
        }
        return new CopilotResponse(answer.toString(), "PGVECTOR_RAG", citations);
    }

    @PostMapping("/deals/{dealId}/summary")
    public CopilotResponse summarizeDeal(@PathVariable Long dealId) {
        var deal = dealService.getDealById(dealId);
        String summary = deal.aiSummary() != null ? deal.aiSummary()
            : deal.discountPct() + "% off " + deal.departureCity() + " to " + deal.arrivalCity() + " with " + deal.availableSeats() + " seats left.";
        return new CopilotResponse(summary + " Recommendation: " + deal.buyAdvice() + " — " + deal.buyAdviceReason() + ".",
            "DEAL_INSIGHT", List.of());
    }
}
