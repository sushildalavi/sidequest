package com.sushildalavi.sidequest.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sushildalavi.sidequest.domain.Place;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class GooglePlacePhotoService {

    private static final URI SEARCH_TEXT_URI = URI.create("https://places.googleapis.com/v1/places:searchText");
    private static final URI UNSPLASH_FALLBACK_URI = URI.create("https://source.unsplash.com/featured/1200x800/?city,architecture");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MeterRegistry meterRegistry;
    private final Map<String, CacheEntry> photoCache = new ConcurrentHashMap<>();
    private static final Duration CACHE_TTL = Duration.ofMinutes(15);

    public GooglePlacePhotoService(
            @org.springframework.beans.factory.annotation.Value("${google.places.api-key:}") String apiKey,
            MeterRegistry meterRegistry) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.meterRegistry = meterRegistry;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public URI resolvePhotoUri(Place place, int maxWidthPx) {
        String cacheKey = place.getId() + ":" + maxWidthPx;
        CacheEntry cached = photoCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            meterRegistry.counter("sidequest.photo.cache.hit").increment();
            return cached.uri();
        }
        meterRegistry.counter("sidequest.photo.cache.miss").increment();

        URI resolved = fetchPhotoUri(place, maxWidthPx).orElse(UNSPLASH_FALLBACK_URI);
        photoCache.put(cacheKey, new CacheEntry(resolved));
        return resolved;
    }

    private java.util.Optional<URI> fetchPhotoUri(Place place, int maxWidthPx) {
        if (apiKey.isBlank()) {
            return java.util.Optional.empty();
        }

        try {
            JsonNode searchRoot = executeSearch(buildTextQuery(place));
            JsonNode firstPlace = searchRoot.path("places").isArray() && !searchRoot.path("places").isEmpty()
                    ? searchRoot.path("places").get(0)
                    : null;
            if (firstPlace == null) {
                return java.util.Optional.empty();
            }

            JsonNode photos = firstPlace.path("photos");
            if (!photos.isArray() || photos.isEmpty()) {
                return java.util.Optional.empty();
            }

            String photoName = photos.get(0).path("name").asText("");
            if (photoName.isBlank()) {
                return java.util.Optional.empty();
            }

            return java.util.Optional.of(resolveMediaUri(photoName, maxWidthPx));
        } catch (Exception ex) {
            return java.util.Optional.empty();
        }
    }

    private JsonNode executeSearch(String textQuery) throws IOException, InterruptedException {
        String payload = objectMapper.writeValueAsString(Map.of("textQuery", textQuery));
        HttpRequest request = HttpRequest.newBuilder(SEARCH_TEXT_URI)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", "places.photos")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IOException("Google Places search failed with HTTP " + response.statusCode());
        }
        return objectMapper.readTree(response.body());
    }

    private URI resolveMediaUri(String photoName, int maxWidthPx) throws IOException, InterruptedException {
        URI mediaUri = URI.create("https://places.googleapis.com/v1/" + photoName + "/media?maxWidthPx="
                + Math.max(320, Math.min(maxWidthPx, 1600)) + "&skipHttpRedirect=true");

        HttpRequest request = HttpRequest.newBuilder(mediaUri)
                .timeout(REQUEST_TIMEOUT)
                .header("X-Goog-Api-Key", apiKey)
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IOException("Google Places photo fetch failed with HTTP " + response.statusCode());
        }

        JsonNode body = objectMapper.readTree(response.body());
        String photoUri = body.path("photoUri").asText("");
        if (photoUri.isBlank()) {
            throw new IOException("Google Places photo response did not include photoUri");
        }
        return URI.create(photoUri);
    }

    private String buildTextQuery(Place place) {
        String category = place.getCategory().name().toLowerCase().replace('_', ' ');
        return "%s %s %s".formatted(place.getName(), place.getNeighborhood(), category);
    }

    private record CacheEntry(URI uri, Instant createdAt) {
        private CacheEntry(URI uri) {
            this(uri, Instant.now());
        }

        private boolean isExpired() {
            return Instant.now().isAfter(createdAt.plus(CACHE_TTL));
        }
    }
}
