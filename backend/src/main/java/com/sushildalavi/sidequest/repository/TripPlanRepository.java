package com.sushildalavi.sidequest.repository;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.TripPlan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripPlanRepository extends JpaRepository<TripPlan, UUID> {

    List<TripPlan> findByProfileKeyOrderByCreatedAtDesc(String profileKey);
}
