package com.sushildalavi.sidequest.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.TripPlan;

public record TripPlanResponse(
        UUID id,
        String title,
        String notes,
        Instant createdAt,
        List<TripStopResponse> stops) {

    public static TripPlanResponse from(TripPlan plan) {
        return new TripPlanResponse(
                plan.getId(),
                plan.getTitle(),
                plan.getNotes(),
                plan.getCreatedAt(),
                plan.getStops().stream().map(TripStopResponse::from).toList());
    }
}
