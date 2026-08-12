package com.sushildalavi.sidequest.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "places")
public class Place {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceCategory category;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private String neighborhood;

    @Column(nullable = false, precision = 10, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 6)
    private BigDecimal longitude;

    @Column(nullable = false, precision = 2, scale = 1)
    private BigDecimal rating;

    @Column(nullable = false)
    private int priceTier;

    @Column(nullable = false)
    private boolean openNow;

    @Column(nullable = false)
    private Instant createdAt;

    protected Place() {
    }

    public Place(String slug, String name, PlaceCategory category, String description, String neighborhood,
            BigDecimal latitude, BigDecimal longitude, BigDecimal rating, int priceTier, boolean openNow,
            Instant createdAt) {
        this.slug = slug;
        this.name = name;
        this.category = category;
        this.description = description;
        this.neighborhood = neighborhood;
        this.latitude = latitude;
        this.longitude = longitude;
        this.rating = rating;
        this.priceTier = priceTier;
        this.openNow = openNow;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public PlaceCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getNeighborhood() {
        return neighborhood;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public int getPriceTier() {
        return priceTier;
    }

    public boolean isOpenNow() {
        return openNow;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
