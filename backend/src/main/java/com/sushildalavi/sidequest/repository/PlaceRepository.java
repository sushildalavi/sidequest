package com.sushildalavi.sidequest.repository;

import java.util.Optional;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.Place;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRepository extends JpaRepository<Place, UUID> {

    Optional<Place> findBySlug(String slug);
}
