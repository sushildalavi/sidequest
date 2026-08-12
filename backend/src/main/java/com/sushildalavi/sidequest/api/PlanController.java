package com.sushildalavi.sidequest.api;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.api.dto.CreatePlanRequest;
import com.sushildalavi.sidequest.api.dto.TripPlanResponse;
import com.sushildalavi.sidequest.service.TripPlanningService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans")
public class PlanController {

    private static final String DEMO_PROFILE = "demo";

    private final TripPlanningService tripPlanningService;

    public PlanController(TripPlanningService tripPlanningService) {
        this.tripPlanningService = tripPlanningService;
    }

    @GetMapping
    public List<TripPlanResponse> listPlans(@RequestHeader(name = "X-Profile-Key", required = false) String profileKey) {
        String effectiveProfileKey = profileKey == null || profileKey.isBlank() ? DEMO_PROFILE : profileKey;
        return tripPlanningService.listPlans(effectiveProfileKey).stream()
                .map(TripPlanResponse::from)
                .toList();
    }

    @PostMapping
    public ResponseEntity<TripPlanResponse> createPlan(
            @Valid @RequestBody CreatePlanRequest request,
            @RequestHeader(name = "X-Profile-Key", required = false) String profileKey) {
        String effectiveProfileKey = profileKey == null || profileKey.isBlank() ? DEMO_PROFILE : profileKey;
        List<UUID> placeIds = request.placeIds() == null ? List.of() : request.placeIds();
        TripPlanResponse response = TripPlanResponse.from(
                tripPlanningService.createPlan(effectiveProfileKey, request.title(), request.notes(), placeIds));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
