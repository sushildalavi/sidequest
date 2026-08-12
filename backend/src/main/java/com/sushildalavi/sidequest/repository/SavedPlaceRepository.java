package com.sushildalavi.sidequest.repository;

import java.util.List;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.SavedPlace;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedPlaceRepository extends JpaRepository<SavedPlace, UUID> {

    boolean existsByProfileKeyAndPlaceId(String profileKey, UUID placeId);

    void deleteByProfileKeyAndPlaceId(String profileKey, UUID placeId);

    List<SavedPlace> findByProfileKeyOrderBySavedAtDesc(String profileKey);
}
