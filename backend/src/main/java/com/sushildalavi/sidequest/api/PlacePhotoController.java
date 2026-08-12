package com.sushildalavi.sidequest.api;

import java.net.URI;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.service.GooglePlacePhotoService;
import com.sushildalavi.sidequest.service.PlaceCatalogService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/places")
public class PlacePhotoController {

    private final PlaceCatalogService placeCatalogService;
    private final GooglePlacePhotoService googlePlacePhotoService;

    public PlacePhotoController(PlaceCatalogService placeCatalogService, GooglePlacePhotoService googlePlacePhotoService) {
        this.placeCatalogService = placeCatalogService;
        this.googlePlacePhotoService = googlePlacePhotoService;
    }

    @GetMapping("/{placeId}/photo")
    public ResponseEntity<Void> photo(
            @PathVariable UUID placeId,
            @RequestParam(defaultValue = "1200") int maxWidthPx) {
        Place place = placeCatalogService.getPlace(placeId);
        URI photoUri = googlePlacePhotoService.resolvePhotoUri(place, maxWidthPx);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, photoUri.toString())
                .build();
    }
}
