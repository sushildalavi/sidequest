package com.sushildalavi.sidequest.api.dto;

import java.util.UUID;

public record RecommendationResponse(
        UUID placeId,
        String reason,
        double score,
        PlaceResponse place) {
}
