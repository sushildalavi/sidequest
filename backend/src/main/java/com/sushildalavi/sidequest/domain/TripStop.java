package com.sushildalavi.sidequest.domain;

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
@Table(name = "trip_stops")
public class TripStop {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private TripPlan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Column(nullable = false)
    private int stopOrder;

    @Column(nullable = false)
    private int stayMinutes;

    protected TripStop() {
    }

    public TripStop(TripPlan plan, Place place, int stopOrder, int stayMinutes) {
        this.plan = plan;
        this.place = place;
        this.stopOrder = stopOrder;
        this.stayMinutes = stayMinutes;
    }

    public UUID getId() {
        return id;
    }

    public TripPlan getPlan() {
        return plan;
    }

    public Place getPlace() {
        return place;
    }

    public int getStopOrder() {
        return stopOrder;
    }

    public int getStayMinutes() {
        return stayMinutes;
    }
}
