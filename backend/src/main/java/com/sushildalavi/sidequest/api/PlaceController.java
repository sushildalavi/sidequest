package com.sushildalavi.sidequest.api;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.api.dto.PlaceResponse;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.service.SpatialPlaceService;
import com.sushildalavi.sidequest.service.PlaceCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

    private final PlaceCatalogService placeCatalogService;
    private final SpatialPlaceService spatialPlaceService;

    public PlaceController(PlaceCatalogService placeCatalogService, SpatialPlaceService spatialPlaceService) {
        this.placeCatalogService = placeCatalogService;
        this.spatialPlaceService = spatialPlaceService;
    }

    @GetMapping
    public List<PlaceResponse> listPlaces(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PlaceCategory category,
            @RequestParam(defaultValue = "false") boolean openNowOnly,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) Double northLatitude,
            @RequestParam(required = false) Double southLatitude,
            @RequestParam(required = false) Double eastLongitude,
            @RequestParam(required = false) Double westLongitude,
            @RequestParam(defaultValue = "50") int limit) {
        if (hasAnySpatialParam(latitude, longitude, radiusKm) && hasAnyViewportParam(northLatitude, southLatitude, eastLongitude, westLongitude)) {
            throw new ResponseStatusException(BAD_REQUEST, "Specify either radius or viewport filters, not both.");
        }
        if (hasAnySpatialParam(latitude, longitude, radiusKm)) {
            requireAll("latitude, longitude, and radiusKm", latitude, longitude, radiusKm);
            return spatialPlaceService.listNearby(q, category, openNowOnly, latitude, longitude, radiusKm, limit).stream()
                    .map(PlaceResponse::from)
                    .toList();
        }
        if (hasAnyViewportParam(northLatitude, southLatitude, eastLongitude, westLongitude)) {
            requireAll("northLatitude, southLatitude, eastLongitude, and westLongitude",
                    northLatitude, southLatitude, eastLongitude, westLongitude);
            return spatialPlaceService.listWithinViewport(q, category, openNowOnly,
                    northLatitude, southLatitude, eastLongitude, westLongitude, limit).stream()
                    .map(PlaceResponse::from)
                    .toList();
        }
        return placeCatalogService.listPlaces(q, category, openNowOnly).stream()
                .map(PlaceResponse::from)
                .toList();
    }

    @GetMapping("/{placeId}")
    public PlaceResponse getPlace(@PathVariable UUID placeId) {
        return PlaceResponse.from(placeCatalogService.getPlace(placeId));
    }

    private boolean hasAnySpatialParam(Double latitude, Double longitude, Double radiusKm) {
        return latitude != null || longitude != null || radiusKm != null;
    }

    private boolean hasAnyViewportParam(Double northLatitude, Double southLatitude, Double eastLongitude, Double westLongitude) {
        return northLatitude != null || southLatitude != null || eastLongitude != null || westLongitude != null;
    }

    private void requireAll(String label, Double... values) {
        for (Double value : values) {
            if (value == null) {
                throw new ResponseStatusException(BAD_REQUEST, "Missing one or more required geo parameters: " + label);
            }
        }
    }
}
