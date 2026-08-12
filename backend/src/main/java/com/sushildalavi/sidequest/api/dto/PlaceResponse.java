package com.sushildalavi.sidequest.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.PlaceCategory;

public record PlaceResponse(
        UUID id,
        String slug,
        String name,
        PlaceCategory category,
        String description,
        String neighborhood,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal rating,
        int priceTier,
        boolean openNow) {

    public static PlaceResponse from(Place place) {
        return new PlaceResponse(
                place.getId(),
                place.getSlug(),
                place.getName(),
                place.getCategory(),
                place.getDescription(),
                place.getNeighborhood(),
                place.getLatitude(),
                place.getLongitude(),
                place.getRating(),
                place.getPriceTier(),
                place.isOpenNow());
    }
}
