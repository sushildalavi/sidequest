package com.sushildalavi.sidequest.api;

import java.util.List;

import com.sushildalavi.sidequest.api.dto.RecommendationResponse;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.service.RecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public List<RecommendationResponse> recommend(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PlaceCategory category,
            @RequestParam(defaultValue = "false") boolean openNowOnly,
            @RequestParam(defaultValue = "4") int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 5));
        return recommendationService.recommend(q, category, openNowOnly, boundedLimit);
    }
}
