package com.sushildalavi.sidequest.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "saved_places")
public class SavedPlace {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String profileKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Column(nullable = false)
    private Instant savedAt;

    protected SavedPlace() {
    }

    public SavedPlace(String profileKey, Place place, Instant savedAt) {
        this.profileKey = profileKey;
        this.place = place;
        this.savedAt = savedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getProfileKey() {
        return profileKey;
    }

    public Place getPlace() {
        return place;
    }

    public Instant getSavedAt() {
        return savedAt;
    }
}
