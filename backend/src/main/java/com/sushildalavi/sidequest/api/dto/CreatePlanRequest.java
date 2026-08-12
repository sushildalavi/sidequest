package com.sushildalavi.sidequest.api.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record CreatePlanRequest(
        @NotBlank String title,
        String notes,
        List<UUID> placeIds) {
}
