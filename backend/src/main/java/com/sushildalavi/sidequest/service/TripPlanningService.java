package com.sushildalavi.sidequest.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.api.dto.SavedPlaceResponse;
import com.sushildalavi.sidequest.api.dto.TripPlanResponse;
import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.SavedPlace;
import com.sushildalavi.sidequest.domain.TripPlan;
import com.sushildalavi.sidequest.domain.TripStop;
import com.sushildalavi.sidequest.repository.SavedPlaceRepository;
import com.sushildalavi.sidequest.repository.TripPlanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TripPlanningService {

    private final PlaceCatalogService placeCatalogService;
    private final SavedPlaceRepository savedPlaceRepository;
    private final TripPlanRepository tripPlanRepository;

    public TripPlanningService(
            PlaceCatalogService placeCatalogService,
            SavedPlaceRepository savedPlaceRepository,
            TripPlanRepository tripPlanRepository) {
        this.placeCatalogService = placeCatalogService;
        this.savedPlaceRepository = savedPlaceRepository;
        this.tripPlanRepository = tripPlanRepository;
    }

    @Transactional
    public void savePlace(String profileKey, UUID placeId) {
        if (savedPlaceRepository.existsByProfileKeyAndPlaceId(profileKey, placeId)) {
            return;
        }
        Place place = placeCatalogService.getPlace(placeId);
        savedPlaceRepository.save(new SavedPlace(profileKey, place, Instant.now()));
    }

    @Transactional
    public void unsavePlace(String profileKey, UUID placeId) {
        savedPlaceRepository.deleteByProfileKeyAndPlaceId(profileKey, placeId);
    }

    @Transactional(readOnly = true)
    public List<SavedPlaceResponse> listSavedPlaces(String profileKey) {
        return savedPlaceRepository.findByProfileKeyOrderBySavedAtDesc(profileKey).stream()
                .map(savedPlace -> SavedPlaceResponse.from(savedPlace.getPlace()))
                .toList();
    }

    @Transactional
    public TripPlanResponse createPlan(String profileKey, String title, String notes, List<UUID> placeIds) {
        TripPlan plan = new TripPlan(profileKey, title, notes, Instant.now());
        int order = 1;
        for (UUID placeId : placeIds) {
            Place place = placeCatalogService.getPlace(placeId);
            plan.getStops().add(new TripStop(plan, place, order++, 90));
        }
        return TripPlanResponse.from(tripPlanRepository.saveAndFlush(plan));
    }

    @Transactional(readOnly = true)
    public List<TripPlanResponse> listPlans(String profileKey) {
        return tripPlanRepository.findByProfileKeyOrderByCreatedAtDesc(profileKey).stream()
                .map(TripPlanResponse::from)
                .toList();
    }
}
