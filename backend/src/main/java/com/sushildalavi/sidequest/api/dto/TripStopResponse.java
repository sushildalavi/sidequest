package com.sushildalavi.sidequest.api.dto;

import com.sushildalavi.sidequest.domain.TripStop;

import java.util.UUID;

public record TripStopResponse(
        UUID id,
        int stopOrder,
        int stayMinutes,
        PlaceResponse place) {

    public static TripStopResponse from(TripStop stop) {
        return new TripStopResponse(
                stop.getId(),
                stop.getStopOrder(),
                stop.getStayMinutes(),
                PlaceResponse.from(stop.getPlace()));
    }
}
