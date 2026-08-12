package com.sushildalavi.sidequest.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.repository.PlaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlaceCatalogService {

    private final PlaceRepository placeRepository;

    public PlaceCatalogService(PlaceRepository placeRepository) {
        this.placeRepository = placeRepository;
    }

    public List<Place> listPlaces(String query, PlaceCategory category, boolean openNowOnly) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return placeRepository.findAll().stream()
                .filter(place -> category == null || place.getCategory() == category)
                .filter(place -> !openNowOnly || place.isOpenNow())
                .filter(place -> normalizedQuery.isBlank()
                        || contains(place.getName(), normalizedQuery)
                        || contains(place.getNeighborhood(), normalizedQuery)
                        || contains(place.getDescription(), normalizedQuery))
                .sorted((left, right) -> right.getRating().compareTo(left.getRating()))
                .toList();
    }

    public Place getPlace(UUID placeId) {
        return placeRepository.findById(placeId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown place: " + placeId));
    }

    private boolean contains(String source, String term) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(term);
    }
}
