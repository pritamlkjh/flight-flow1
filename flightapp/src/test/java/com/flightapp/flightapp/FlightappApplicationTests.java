package com.flightapp.flightapp;

import com.flightapp.flightapp.deal.DealService;
import com.flightapp.flightapp.deal.DealStatus;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo.enabled=true")
@AutoConfigureMockMvc
class FlightappApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DealService dealService;

    @Autowired
    private JwtService jwtService;

    @Test
    void contextLoadsAndPublicStatusWorks() throws Exception {
        mockMvc.perform(get("/api/v1/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void adminEndpointsRejectUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/admin/deals"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void demoUserCannotAccessAdminEndpoints() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/demo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"USER\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String token = body.split("\"accessToken\":\"")[1].split("\"")[0];

        mockMvc.perform(get("/api/v1/admin/analytics")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
    }

    @Test
    void demoAdminCanReadAnalyticsAndDeals() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/demo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String token = body.split("\"accessToken\":\"")[1].split("\"")[0];

        mockMvc.perform(get("/api/v1/admin/analytics")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.liveDeals").isNumber());
    }

    @Test
    void fuzzyAirportSearchAndConnectingRoutesWork() throws Exception {
        mockMvc.perform(get("/api/v1/airports").param("q", "calcutta"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("CCU"));

        mockMvc.perform(get("/api/v1/deals/connecting")
                .param("from", "CCU")
                .param("to", "GOI"))
            .andExpect(status().isOk());
    }

    @Test
    void pgvectorRecommendationsAndRagCopilotWork() throws Exception {
        mockMvc.perform(get("/api/v1/recommendations/home"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pickedForYou").isArray());

        mockMvc.perform(post("/api/v1/deals/search/nl")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"cheapest non-stop from Kolkata to Delhi under 5000\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.from").value("CCU"))
            .andExpect(jsonPath("$.to").value("DEL"));

        mockMvc.perform(post("/api/v1/ai/copilot")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"What is the cancellation refund policy for SAVER fare?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.citations").isNotEmpty());
    }

    @Test
    void dealQualityEvaluationAndJwtHashWork() {
        FlightDeal d = FlightDeal.builder()
            .originalPrice(new BigDecimal("7000"))
            .price(new BigDecimal("4200"))
            .totalSeats(30).availableSeats(6)
            .status(DealStatus.LIVE)
            .expiryTime(Instant.now().plus(12, ChronoUnit.HOURS))
            .build();
        assertEquals("GREAT_DEAL", dealService.evaluateQuality(d, new BigDecimal("6000")).label());
        assertEquals("BOOK_NOW", dealService.evaluateBuyAdvice(d, new BigDecimal("6000")).advice());
        assertEquals(64, jwtService.hashToken("sample").length());
    }

    @Test
    void corsAllowsNetlifyAndBlocksUnknownOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/ai/copilot")
                .header("Origin", "https://flight-flow1.netlify.app")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://flight-flow1.netlify.app"));

        mockMvc.perform(options("/api/v1/status")
                .header("Origin", "https://deploy-preview-3--flight-flow1.netlify.app")
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://deploy-preview-3--flight-flow1.netlify.app"));

        mockMvc.perform(options("/api/v1/status")
                .header("Origin", "https://evil.example.com")
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isForbidden());
    }
}
