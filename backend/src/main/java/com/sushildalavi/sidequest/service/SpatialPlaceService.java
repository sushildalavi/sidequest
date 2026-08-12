package com.sushildalavi.sidequest.service;

import java.util.List;
import java.util.Locale;

import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.repository.PlaceRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SpatialPlaceService {

    private final EntityManager entityManager;
    private final PlaceRepository placeRepository;
    private final boolean spatialEnabled;
    private final String tableName;
    private final boolean postgresDatasource;

    public SpatialPlaceService(
            EntityManager entityManager,
            PlaceRepository placeRepository,
            @Value("${sidequest.spatial.enabled:false}") boolean spatialEnabled,
            @Value("${sidequest.spatial.table-name:places}") String tableName,
            @Value("${spring.datasource.url:}") String datasourceUrl) {
        this.entityManager = entityManager;
        this.placeRepository = placeRepository;
        this.spatialEnabled = spatialEnabled;
        this.tableName = tableName;
        this.postgresDatasource = datasourceUrl != null && datasourceUrl.startsWith("jdbc:postgresql:");
    }

    public List<Place> listNearby(
            String query,
            PlaceCategory category,
            boolean openNowOnly,
            double latitude,
            double longitude,
            double radiusKm,
            int limit) {
        if (!isSpatialQueryEnabled()) {
            return fallbackNearby(query, category, openNowOnly, latitude, longitude, radiusKm, limit);
        }

        String sql = """
                select p.*
                from %s p
                where (:category = '' or p.category = :category)
                  and (:openNowOnly = false or p.open_now = true)
                  and (
                        :query = ''
                        or lower(p.name) like :term
                        or lower(p.neighborhood) like :term
                        or lower(p.description) like :term
                      )
                  and st_dwithin(
                        p.location_geog,
                        st_setsrid(st_makepoint(:longitude, :latitude), 4326)::geography,
                        :radiusMeters
                      )
                order by st_distance(
                    p.location_geog,
                    st_setsrid(st_makepoint(:longitude, :latitude), 4326)::geography
                ) asc, p.rating desc
                """
                .formatted(sanitizedTableName());

        Query nativeQuery = entityManager.createNativeQuery(sql, Place.class);
        bindSharedParameters(nativeQuery, query, category, openNowOnly, limit);
        nativeQuery.setParameter("latitude", latitude);
        nativeQuery.setParameter("longitude", longitude);
        nativeQuery.setParameter("radiusMeters", Math.max(0.1d, radiusKm) * 1000d);
        nativeQuery.setMaxResults(Math.max(1, Math.min(limit, 100)));
        @SuppressWarnings("unchecked")
        List<Place> places = nativeQuery.getResultList();
        return places;
    }

    public List<Place> listWithinViewport(
            String query,
            PlaceCategory category,
            boolean openNowOnly,
            double northLatitude,
            double southLatitude,
            double eastLongitude,
            double westLongitude,
            int limit) {
        if (!isSpatialQueryEnabled()) {
            return fallbackViewport(query, category, openNowOnly, northLatitude, southLatitude, eastLongitude, westLongitude, limit);
        }

        String sql = """
                select p.*
                from %s p
                where (:category = '' or p.category = :category)
                  and (:openNowOnly = false or p.open_now = true)
                  and (
                        :query = ''
                        or lower(p.name) like :term
                        or lower(p.neighborhood) like :term
                        or lower(p.description) like :term
                      )
                  and p.location_geom && st_makeenvelope(:westLongitude, :southLatitude, :eastLongitude, :northLatitude, 4326)
                order by p.rating desc, p.created_at desc
                """
                .formatted(sanitizedTableName());

        Query nativeQuery = entityManager.createNativeQuery(sql, Place.class);
        bindSharedParameters(nativeQuery, query, category, openNowOnly, limit);
        nativeQuery.setParameter("northLatitude", northLatitude);
        nativeQuery.setParameter("southLatitude", southLatitude);
        nativeQuery.setParameter("eastLongitude", eastLongitude);
        nativeQuery.setParameter("westLongitude", westLongitude);
        nativeQuery.setMaxResults(Math.max(1, Math.min(limit, 100)));
        @SuppressWarnings("unchecked")
        List<Place> places = nativeQuery.getResultList();
        return places;
    }

    private void bindSharedParameters(Query query, String rawQuery, PlaceCategory category, boolean openNowOnly, int limit) {
        String normalizedQuery = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        query.setParameter("query", normalizedQuery);
        query.setParameter("term", "%" + normalizedQuery + "%");
        query.setParameter("category", category == null ? "" : category.name());
        query.setParameter("openNowOnly", openNowOnly);
    }

    private List<Place> fallbackNearby(
            String query,
            PlaceCategory category,
            boolean openNowOnly,
            double latitude,
            double longitude,
            double radiusKm,
            int limit) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        double effectiveRadiusKm = Math.max(0.1d, radiusKm);
        return placeRepository.findAll().stream()
                .filter(place -> category == null || place.getCategory() == category)
                .filter(place -> !openNowOnly || place.isOpenNow())
                .filter(place -> normalizedQuery.isBlank()
                        || contains(place.getName(), normalizedQuery)
                        || contains(place.getNeighborhood(), normalizedQuery)
                        || contains(place.getDescription(), normalizedQuery))
                .filter(place -> distanceKm(place, latitude, longitude) <= effectiveRadiusKm)
                .sorted((left, right) -> {
                    int byDistance = Double.compare(distanceKm(left, latitude, longitude), distanceKm(right, latitude, longitude));
                    if (byDistance != 0) {
                        return byDistance;
                    }
                    return right.getRating().compareTo(left.getRating());
                })
                .limit(Math.max(1, limit))
                .toList();
    }

    private List<Place> fallbackViewport(
            String query,
            PlaceCategory category,
            boolean openNowOnly,
            double northLatitude,
            double southLatitude,
            double eastLongitude,
            double westLongitude,
            int limit) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        double minLatitude = Math.min(southLatitude, northLatitude);
        double maxLatitude = Math.max(southLatitude, northLatitude);
        double minLongitude = Math.min(westLongitude, eastLongitude);
        double maxLongitude = Math.max(westLongitude, eastLongitude);
        return placeRepository.findAll().stream()
                .filter(place -> category == null || place.getCategory() == category)
                .filter(place -> !openNowOnly || place.isOpenNow())
                .filter(place -> normalizedQuery.isBlank()
                        || contains(place.getName(), normalizedQuery)
                        || contains(place.getNeighborhood(), normalizedQuery)
                        || contains(place.getDescription(), normalizedQuery))
                .filter(place -> inViewport(place, minLatitude, maxLatitude, minLongitude, maxLongitude))
                .sorted((left, right) -> right.getRating().compareTo(left.getRating()))
                .limit(Math.max(1, limit))
                .toList();
    }

    private boolean inViewport(Place place, double minLatitude, double maxLatitude, double minLongitude, double maxLongitude) {
        double latitude = place.getLatitude().doubleValue();
        double longitude = place.getLongitude().doubleValue();
        return latitude >= minLatitude && latitude <= maxLatitude && longitude >= minLongitude && longitude <= maxLongitude;
    }

    private double distanceKm(Place place, double latitude, double longitude) {
        double earthRadiusKm = 6371.0d;
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(place.getLatitude().doubleValue());
        double deltaLat = Math.toRadians(place.getLatitude().doubleValue() - latitude);
        double deltaLon = Math.toRadians(place.getLongitude().doubleValue() - longitude);
        double a = Math.sin(deltaLat / 2d) * Math.sin(deltaLat / 2d)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLon / 2d) * Math.sin(deltaLon / 2d);
        return earthRadiusKm * 2d * Math.atan2(Math.sqrt(a), Math.sqrt(1d - a));
    }

    private boolean contains(String source, String term) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(term);
    }

    private boolean isSpatialQueryEnabled() {
        return spatialEnabled && postgresDatasource;
    }

    private String sanitizedTableName() {
        if (tableName == null || !tableName.matches("[A-Za-z0-9_]+")) {
            return "places";
        }
        return tableName;
    }
}
