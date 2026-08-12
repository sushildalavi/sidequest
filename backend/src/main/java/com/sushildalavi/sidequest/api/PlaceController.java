package com.sushildalavi.sidequest.api;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.api.dto.PlaceResponse;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.service.PlaceCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

    private final PlaceCatalogService placeCatalogService;

    public PlaceController(PlaceCatalogService placeCatalogService) {
        this.placeCatalogService = placeCatalogService;
    }

    @GetMapping
    public List<PlaceResponse> listPlaces(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PlaceCategory category,
            @RequestParam(defaultValue = "false") boolean openNowOnly) {
        return placeCatalogService.listPlaces(q, category, openNowOnly).stream()
                .map(PlaceResponse::from)
                .toList();
    }

    @GetMapping("/{placeId}")
    public PlaceResponse getPlace(@PathVariable UUID placeId) {
        return PlaceResponse.from(placeCatalogService.getPlace(placeId));
    }
}
