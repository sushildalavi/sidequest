package com.sushildalavi.sidequest.api.dto;

import com.sushildalavi.sidequest.domain.Place;

public record SavedPlaceResponse(PlaceResponse place) {

    public static SavedPlaceResponse from(Place place) {
        return new SavedPlaceResponse(PlaceResponse.from(place));
    }
}
