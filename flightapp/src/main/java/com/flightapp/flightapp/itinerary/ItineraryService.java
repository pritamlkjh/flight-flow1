package com.flightapp.flightapp.itinerary;

import com.flightapp.flightapp.ai.LlmClient;
import com.flightapp.flightapp.booking.Booking;
import com.flightapp.flightapp.booking.BookingRepository;
import com.flightapp.flightapp.common.BusinessRuleException;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.recommendation.Destination;
import com.flightapp.flightapp.recommendation.DestinationRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ItineraryService {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final ItineraryRepository itineraryRepository;
    private final DestinationRepository destinationRepository;
    private final BookingRepository bookingRepository;
    private final FlightDealRepository dealRepository;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    @Transactional
    public Itinerary generate(Long userId, ItineraryDtos.GenerateRequest req) {
        FlightDeal deal = null;
        BigDecimal flightCost = BigDecimal.ZERO;
        LocalDate startDate = req.startDate() != null ? req.startDate() : LocalDate.now(IST).plusDays(5);
        int arrivalHour = 10;

        if (req.bookingId() != null) {
            Booking b = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
            if (!b.getUserId().equals(userId)) throw new BusinessRuleException("FORBIDDEN", "Not your booking.");
            deal = dealRepository.findById(b.getDealId()).orElse(null);
            flightCost = b.getTotalAmount();
        } else if (req.dealId() != null) {
            deal = dealRepository.findById(req.dealId()).orElse(null);
            if (deal != null) flightCost = deal.getPrice().multiply(BigDecimal.valueOf(req.travelersCount()));
        }

        if (deal != null) {
            ZonedDateTime arrIst = deal.getArrivalTime().atZone(IST);
            startDate = arrIst.toLocalDate();
            arrivalHour = Math.min(20, Math.max(8, arrIst.getHour() + 2)); // flight-time anchor: landing + transfer buffer
        }

        String destCode = deal != null ? deal.getArrivalCode()
            : (req.destinationCode() != null && !req.destinationCode().isBlank() ? req.destinationCode().toUpperCase() : "GOI");
        Destination dest = destinationRepository.findByAirportCodeIgnoreCase(destCode)
            .orElseThrow(() -> new ResourceNotFoundException("Destination profile not found for " + destCode));

        int daysCount = Math.max(1, Math.min(7, req.durationDays()));
        String pace = req.pace() != null ? req.pace().toUpperCase() : "BALANCED";
        int perDay = "RELAXED".equals(pace) ? 2 : "PACKED".equals(pace) ? 4 : 3;
        List<String> interests = req.interests() != null ? req.interests() : List.of();

        List<HighlightPoi> pois = parseHighlights(dest.getHighlightsJson());
        // Prioritize POIs matching user interests
        Set<String> interestSet = new HashSet<>();
        interests.forEach(s -> interestSet.add(s.trim().toUpperCase()));
        pois.sort((a, b) -> {
            int ma = interestSet.contains(a.category().toUpperCase()) ? 1 : 0;
            int mb = interestSet.contains(b.category().toUpperCase()) ? 1 : 0;
            return Integer.compare(mb, ma);
        });

        String title = daysCount + "-Day " + dest.getName() + " Escape";
        BigDecimal estStay = dest.getAvgDailyBudget().multiply(new BigDecimal("0.45")).multiply(BigDecimal.valueOf(Math.max(1, daysCount - 1) * Math.max(1, (int) Math.ceil(req.travelersCount() / 2.0))));
        BigDecimal estFood = dest.getAvgDailyBudget().multiply(new BigDecimal("0.30")).multiply(BigDecimal.valueOf(daysCount * req.travelersCount()));
        BigDecimal estTransit = dest.getAvgDailyBudget().multiply(new BigDecimal("0.20")).multiply(BigDecimal.valueOf(daysCount));

        Itinerary itinerary = Itinerary.builder()
            .userId(userId)
            .bookingId(req.bookingId())
            .dealId(deal != null ? deal.getId() : req.dealId())
            .title(title)
            .destinationCode(dest.getAirportCode())
            .destinationCity(dest.getName())
            .startDate(startDate)
            .endDate(startDate.plusDays(daysCount - 1L))
            .travelersCount(req.travelersCount())
            .targetBudget(req.targetBudget())
            .flightCost(flightCost)
            .estimatedStayCost(estStay)
            .estimatedFoodCost(estFood)
            .estimatedTransitCost(estTransit)
            .pace(pace)
            .travelGroup(req.travelGroup() != null ? req.travelGroup().toUpperCase() : "FRIENDS")
            .interests(String.join(",", interests))
            .packingChecklist(dest.getPackingTips())
            .transitTips(dest.getTransitTips())
            .shareToken(UUID.randomUUID().toString().replace("-", "").substring(0, 16))
            .isPublic(false)
            .generationSource(llmClient.isExternalConfigured() ? "AI_HYBRID" : "FLIGHT_AWARE_CURATED")
            .build();

        int poiIdx = 0;
        String[] dayThemes = {"Arrival & First Impressions", "Local Culture & Highlights", "Signature Experiences", "Hidden Gems & Scenic Trails", "Markets & Slow Exploration", "Leisure & Coastal/Hill Views", "Souvenirs & Departure"};
        String[][] slotWindows = {{"09:30", "11:30"}, {"12:30", "14:30"}, {"15:30", "18:00"}, {"19:00", "21:00"}};

        for (int d = 1; d <= daysCount; d++) {
            ItineraryDay day = ItineraryDay.builder()
                .itinerary(itinerary)
                .dayNumber(d)
                .dayDate(startDate.plusDays(d - 1L))
                .theme(d == daysCount && daysCount > 1 ? "Wrap-Up & Departure Buffer" : dayThemes[(d - 1) % dayThemes.length])
                .build();

            int countForDay = (d == 1 && arrivalHour >= 15) ? Math.min(2, perDay) : perDay;
            for (int s = 0; s < countForDay && !pois.isEmpty(); s++) {
                HighlightPoi p = pois.get(poiIdx % pois.size());
                poiIdx++;
                int startHr = (d == 1) ? Math.min(20, arrivalHour + s * 2) : Integer.parseInt(slotWindows[s % slotWindows.length][0].substring(0, 2));
                String st = String.format("%02d:00", startHr);
                String en = String.format("%02d:00", Math.min(22, startHr + 2));
                String note = (d == 1 && s == 0 && deal != null)
                    ? "Anchored after landing on " + deal.getFlightNumber() + " (2h airport transfer buffer). " + p.notes()
                    : (d == daysCount && s == countForDay - 1) ? p.notes() + " Leave 2.5h buffer for airport check-in."
                    : p.notes();

                day.getItems().add(ItineraryItem.builder()
                    .day(day)
                    .title(p.title())
                    .category(p.category())
                    .startTime(st)
                    .endTime(en)
                    .locationName(dest.getName())
                    .latitude(p.lat())
                    .longitude(p.lng())
                    .estimatedCost(BigDecimal.valueOf(p.cost()).multiply(BigDecimal.valueOf(req.travelersCount())))
                    .notes(note)
                    .sortOrder(s)
                    .build());
            }
            itinerary.getDays().add(day);
        }

        // Optional LLM polish for custom packing/theme summary if API key is configured
        if (llmClient.isExternalConfigured()) {
            String prompt = "Give 1 short comma-separated packing checklist (max 8 items) for " + dest.getName()
                + " in month " + startDate.getMonthValue() + " for a " + itinerary.getTravelGroup() + " trip.";
            llmClient.completeCached("pack:" + destCode, "Respond only with a concise packing checklist sentence.", prompt, 1440)
                .ifPresent(itinerary::setPackingChecklist);
        }

        return itineraryRepository.save(itinerary);
    }

    public List<Itinerary> listMine(Long userId) {
        return itineraryRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public Itinerary getAuthorized(Long id, Long userId) {
        Itinerary it = itineraryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Itinerary not found."));
        if (!it.getUserId().equals(userId)) throw new BusinessRuleException("FORBIDDEN", "Not your itinerary.");
        return it;
    }

    public Itinerary getShared(String shareToken) {
        Itinerary it = itineraryRepository.findByShareToken(shareToken)
            .orElseThrow(() -> new ResourceNotFoundException("Shared itinerary not found."));
        if (!it.isPublic()) throw new BusinessRuleException("PRIVATE_ITINERARY", "This itinerary is private.");
        return it;
    }

    @Transactional
    public Itinerary update(Long id, Long userId, ItineraryDtos.UpdateItineraryRequest req) {
        Itinerary it = getAuthorized(id, userId);
        it.setTitle(req.title().trim());
        if (req.targetBudget() != null) it.setTargetBudget(req.targetBudget());
        it.setPublic(req.isPublic());
        if (req.packingChecklist() != null) it.setPackingChecklist(req.packingChecklist());
        it.setUpdatedAt(Instant.now());

        if (req.days() != null) {
            it.getDays().clear();
            for (ItineraryDtos.DayInput di : req.days()) {
                ItineraryDay day = ItineraryDay.builder()
                    .itinerary(it)
                    .dayNumber(di.dayNumber())
                    .dayDate(di.dayDate() != null ? di.dayDate() : it.getStartDate().plusDays(Math.max(0, di.dayNumber() - 1)))
                    .theme(di.theme())
                    .build();
                if (di.items() != null) {
                    int idx = 0;
                    for (ItineraryDtos.ItemInput ii : di.items()) {
                        day.getItems().add(ItineraryItem.builder()
                            .day(day)
                            .title(ii.title())
                            .category(ii.category() != null ? ii.category().toUpperCase() : "SIGHTSEEING")
                            .startTime(ii.startTime())
                            .endTime(ii.endTime())
                            .locationName(ii.locationName())
                            .latitude(ii.latitude())
                            .longitude(ii.longitude())
                            .estimatedCost(ii.estimatedCost() != null ? ii.estimatedCost() : BigDecimal.ZERO)
                            .notes(ii.notes())
                            .sortOrder(idx++)
                            .build());
                    }
                }
                it.getDays().add(day);
            }
        }
        return itineraryRepository.save(it);
    }

    @Transactional
    public Itinerary reorderItems(Long id, Long userId, ItineraryDtos.ReorderRequest req) {
        Itinerary it = getAuthorized(id, userId);
        Map<Long, ItineraryDay> dayMap = new HashMap<>();
        Map<Long, ItineraryItem> itemMap = new HashMap<>();
        for (ItineraryDay d : it.getDays()) {
            dayMap.put(d.getId(), d);
            for (ItineraryItem item : d.getItems()) itemMap.put(item.getId(), item);
        }
        for (ItineraryDtos.ReorderItemRef m : req.moves()) {
            ItineraryItem item = itemMap.get(m.itemId());
            ItineraryDay target = dayMap.get(m.targetDayId());
            if (item == null || target == null) continue;
            if (!item.getDay().getId().equals(target.getId())) {
                item.getDay().getItems().remove(item);
                item.setDay(target);
                target.getItems().add(item);
            }
            item.setSortOrder(m.sortOrder());
        }
        it.setUpdatedAt(Instant.now());
        return itineraryRepository.save(it);
    }

    @Transactional
    public Itinerary upvoteSharedItem(String shareToken, Long itemId) {
        Itinerary it = getShared(shareToken);
        for (ItineraryDay d : it.getDays()) {
            for (ItineraryItem item : d.getItems()) {
                if (item.getId().equals(itemId)) {
                    item.setUpvotes(item.getUpvotes() + 1);
                    return itineraryRepository.save(it);
                }
            }
        }
        throw new ResourceNotFoundException("Itinerary item not found.");
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Itinerary it = getAuthorized(id, userId);
        itineraryRepository.delete(it);
    }

    public byte[] exportPdf(Itinerary it) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(25, 78, 175));
            Font dayFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(15, 23, 42));
            Font body = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);

            doc.add(new Paragraph(it.getTitle(), titleFont));
            doc.add(new Paragraph(it.getDestinationCity() + " (" + it.getDestinationCode() + ")  |  "
                + it.getStartDate() + " to " + it.getEndDate() + "  |  " + it.getTravelersCount() + " traveler(s)  |  Pace: " + it.getPace(), body));
            doc.add(new Paragraph("Target Budget: ₹" + it.getTargetBudget() + "  |  Flight: ₹" + it.getFlightCost()
                + "  |  Est. Stay: ₹" + it.getEstimatedStayCost() + "  |  Food: ₹" + it.getEstimatedFoodCost()
                + "  |  Transit: ₹" + it.getEstimatedTransitCost(), body));
            doc.add(Chunk.NEWLINE);

            for (ItineraryDay day : it.getDays()) {
                doc.add(new Paragraph("Day " + day.getDayNumber() + " (" + day.getDayDate() + ") — " + day.getTheme(), dayFont));
                for (ItineraryItem item : day.getItems()) {
                    doc.add(new Paragraph("  • " + item.getStartTime() + "-" + item.getEndTime() + "  " + item.getTitle()
                        + " [" + item.getCategory() + "]  (Est. ₹" + item.getEstimatedCost() + ") — " + (item.getNotes() != null ? item.getNotes() : ""), body));
                }
                doc.add(Chunk.NEWLINE);
            }
            doc.add(new Paragraph("Airport & Transit Tips: " + it.getTransitTips(), body));
            doc.add(new Paragraph("Packing Checklist: " + it.getPackingChecklist(), body));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate itinerary PDF: " + e.getMessage(), e);
        }
    }

    public String exportIcs(Itinerary it) {
        StringBuilder sb = new StringBuilder("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//FlightFlow Itinerary//EN\r\n");
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyyMMdd");
        for (ItineraryDay day : it.getDays()) {
            for (ItineraryItem item : day.getItems()) {
                String dStr = day.getDayDate().format(df);
                String st = item.getStartTime().replace(":", "") + "00";
                String en = item.getEndTime().replace(":", "") + "00";
                sb.append("BEGIN:VEVENT\r\n")
                    .append("UID:it-").append(it.getId()).append("-").append(item.getId()).append("@flightflow.in\r\n")
                    .append("DTSTART:").append(dStr).append("T").append(st).append("\r\n")
                    .append("DTEND:").append(dStr).append("T").append(en).append("\r\n")
                    .append("SUMMARY:").append(item.getTitle()).append(" (").append(it.getDestinationCity()).append(")\r\n")
                    .append("DESCRIPTION:").append(item.getNotes() != null ? item.getNotes().replace("\n", " ") : "").append("\r\n")
                    .append("END:VEVENT\r\n");
            }
        }
        return sb.append("END:VCALENDAR\r\n").toString();
    }

    private List<HighlightPoi> parseHighlights(String json) {
        try {
            return new ArrayList<>(objectMapper.readValue(json, new TypeReference<List<HighlightPoi>>() {}));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private record HighlightPoi(String title, String category, double cost, double lat, double lng, String notes) {}
}
