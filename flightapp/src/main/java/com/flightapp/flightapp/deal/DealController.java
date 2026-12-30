package com.flightapp.flightapp.deal;

import com.flightapp.flightapp.common.PageResponse;
import com.flightapp.flightapp.recommendation.Destination;
import com.flightapp.flightapp.recommendation.DestinationRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DealController {
    private final DealService dealService;
    private final NlSearchService nlSearchService;
    private final DestinationRepository destinationRepository;

    @GetMapping("/deals")
    public PageResponse<DealDtos.DealDto> listDeals(
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Integer maxStops,
        @RequestParam(required = false) String airline,
        @RequestParam(required = false) String cabin,
        @RequestParam(required = false) String timeBand,
        @RequestParam(defaultValue = "price") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return dealService.searchDeals(from, to, maxPrice, maxStops, airline, cabin, timeBand, sortBy, page, size);
    }

    @GetMapping("/deals/{id}")
    public DealDtos.DealDto getDeal(@PathVariable Long id) {
        return dealService.getDealById(id);
    }

    @GetMapping("/deals/{id}/price-analysis")
    public DealDtos.PriceAnalysisDto priceAnalysis(@PathVariable Long id) {
        return dealService.getPriceAnalysis(id);
    }

    @GetMapping("/deals/connecting")
    public List<DealDtos.ConnectingRouteDto> connectingRoutes(@RequestParam String from, @RequestParam String to) {
        return dealService.findConnectingRoutes(from, to);
    }

    @GetMapping("/deals/heatmap")
    public List<DealDtos.HeatmapCellDto> heatmap(
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to
    ) {
        return dealService.getPriceHeatmap(from, to);
    }

    @GetMapping("/deals/explore")
    public List<DealDtos.ExploreDestinationDto> explore(
        @RequestParam(defaultValue = "CCU") String from,
        @RequestParam(required = false) BigDecimal maxPrice
    ) {
        return dealService.exploreByBudget(from, maxPrice);
    }

    @PostMapping("/deals/search/nl")
    public DealDtos.NlSearchResponse nlSearch(@Valid @RequestBody DealDtos.NlSearchRequest req) {
        return nlSearchService.searchNaturalLanguage(req.query());
    }

    @GetMapping("/destinations")
    public List<Destination> listDestinations() {
        return destinationRepository.findAll();
    }
}
