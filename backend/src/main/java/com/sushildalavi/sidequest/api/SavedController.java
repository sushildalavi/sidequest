package com.sushildalavi.sidequest.api;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.api.dto.SavedPlaceResponse;
import com.sushildalavi.sidequest.service.TripPlanningService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/saved")
public class SavedController {

    private static final String DEMO_PROFILE = "demo";

    private final TripPlanningService tripPlanningService;

    public SavedController(TripPlanningService tripPlanningService) {
        this.tripPlanningService = tripPlanningService;
    }

    @GetMapping
    public List<SavedPlaceResponse> listSavedPlaces(@RequestHeader(name = "X-Profile-Key", required = false) String profileKey) {
        String effectiveProfileKey = profileKey == null || profileKey.isBlank() ? DEMO_PROFILE : profileKey;
        return tripPlanningService.listSavedPlaces(effectiveProfileKey).stream()
                .map(SavedPlaceResponse::from)
                .toList();
    }

    @PutMapping("/{placeId}")
    public ResponseEntity<Void> savePlace(@PathVariable UUID placeId,
            @RequestHeader(name = "X-Profile-Key", required = false) String profileKey) {
        tripPlanningService.savePlace(profileKey == null || profileKey.isBlank() ? DEMO_PROFILE : profileKey, placeId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{placeId}")
    public ResponseEntity<Void> unsavePlace(@PathVariable UUID placeId,
            @RequestHeader(name = "X-Profile-Key", required = false) String profileKey) {
        tripPlanningService.unsavePlace(profileKey == null || profileKey.isBlank() ? DEMO_PROFILE : profileKey, placeId);
        return ResponseEntity.noContent().build();
    }
}
