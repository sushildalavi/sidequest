package com.sushildalavi.sidequest.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "trip_plans")
public class TripPlan {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String profileKey;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String notes;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stopOrder ASC")
    private List<TripStop> stops = new ArrayList<>();

    protected TripPlan() {
    }

    public TripPlan(String profileKey, String title, String notes, Instant createdAt) {
        this.profileKey = profileKey;
        this.title = title;
        this.notes = notes;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getProfileKey() {
        return profileKey;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<TripStop> getStops() {
        return stops;
    }
}
