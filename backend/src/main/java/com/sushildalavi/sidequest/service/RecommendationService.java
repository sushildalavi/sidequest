package com.sushildalavi.sidequest.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sushildalavi.sidequest.api.dto.PlaceResponse;
import com.sushildalavi.sidequest.api.dto.RecommendationResponse;
import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import org.springframework.beans.factory.annotation.Value;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {

    private final PlaceCatalogService placeCatalogService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;
    private final String openAiApiKey;
    private final String model;
    private final URI openAiResponsesUri;
    private final Duration requestTimeout;
    private final MeterRegistry meterRegistry;
    private final Map<String, CacheEntry> recommendationCache = new ConcurrentHashMap<>();
    private final Map<String, Object> cacheLocks = new ConcurrentHashMap<>();
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    public RecommendationService(
            PlaceCatalogService placeCatalogService,
            @Value("${openai.api-key:}") String openAiApiKey,
            @Value("${openai.model:gpt-4o-mini}") String model,
            @Value("${openai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${openai.request-timeout-ms:30000}") long requestTimeoutMs,
            MeterRegistry meterRegistry) {
        this.placeCatalogService = placeCatalogService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.openAiApiKey = openAiApiKey;
        this.model = model;
        this.openAiResponsesUri = URI.create(baseUrl.endsWith("/responses") ? baseUrl : baseUrl + "/responses");
        this.requestTimeout = Duration.ofMillis(Math.max(50, requestTimeoutMs));
        this.meterRegistry = meterRegistry;
    }

    public List<RecommendationResponse> recommend(String query, PlaceCategory category, boolean openNowOnly, int limit) {
        String cacheKey = buildCacheKey(query, category, openNowOnly, limit);
        CacheEntry cached = recommendationCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            increment("sidequest.recommendation.cache.hit");
            return cached.value();
        }

        synchronized (cacheLocks.computeIfAbsent(cacheKey, ignored -> new Object())) {
            cached = recommendationCache.get(cacheKey);
            if (cached != null && !cached.isExpired()) {
                increment("sidequest.recommendation.cache.hit");
                return cached.value();
            }

            increment("sidequest.recommendation.cache.miss");

            List<Place> candidates = placeCatalogService.listPlaces(query, category, openNowOnly);
            if (candidates.isEmpty()) {
                return List.of();
            }

            List<RecommendationResponse> result;
            if (openAiApiKey == null || openAiApiKey.isBlank()) {
                increment("sidequest.recommendation.fallback.missing-key");
                result = fallbackRecommendations(candidates, limit, "OpenAI API key is not configured yet.");
            } else {
                try {
                    result = callOpenAi(query, category, openNowOnly, candidates, limit);
                } catch (Exception exception) {
                    increment("sidequest.recommendation.fallback.model-failure");
                    result = fallbackRecommendations(candidates, limit, "Using a local fallback because the model call failed.");
                }
            }

            recommendationCache.put(cacheKey, new CacheEntry(List.copyOf(result)));
            return result;
        }
    }

    private List<RecommendationResponse> callOpenAi(
            String query,
            PlaceCategory category,
            boolean openNowOnly,
            List<Place> candidates,
            int limit) throws IOException, InterruptedException {
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("store", false);
        requestBody.put("input", buildPrompt(query, category, openNowOnly, candidates, limit));
        requestBody.set("text", buildTextFormat());

        HttpRequest request = HttpRequest.newBuilder(openAiResponsesUri)
                .timeout(requestTimeout)
                .header("Authorization", "Bearer " + openAiApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("OpenAI request failed with HTTP " + response.statusCode());
        }

        String outputText = extractOutputText(objectMapper.readTree(response.body()));
        JsonNode recommendationRoot = objectMapper.readTree(outputText);
        return parseRecommendations(recommendationRoot.path("recommendations"), candidates, limit);
    }

    private String buildPrompt(String query, PlaceCategory category, boolean openNowOnly, List<Place> candidates, int limit)
            throws IOException {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("query", query == null ? "" : query.trim());
        context.put("category", category == null ? "ALL" : category.name());
        context.put("openNowOnly", openNowOnly);
        context.put("limit", limit);
        context.put("candidates", candidates.stream().map(this::candidateSummary).toList());

        return """
                You are Sidequest's local discovery recommender.
                Use only the candidate places provided below.
                Return concise reasons for each recommendation.
                Keep the ranking grounded in the user's current filters and search intent.
                Return at most %d recommendations.
                %s
                """.formatted(limit, objectMapper.writeValueAsString(context));
    }

    private ObjectNode buildTextFormat() {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");

        ObjectNode properties = schema.putObject("properties");
        ObjectNode recommendationsSchema = properties.putObject("recommendations");
        recommendationsSchema.put("type", "array");
        ObjectNode itemsSchema = recommendationsSchema.putObject("items");
        itemsSchema.put("type", "object");
        ObjectNode recommendationProps = itemsSchema.putObject("properties");
        recommendationProps.putObject("placeId").put("type", "string");
        recommendationProps.putObject("reason").put("type", "string");
        recommendationProps.putObject("score").put("type", "number");
        itemsSchema.putArray("required").add("placeId").add("reason").add("score");
        itemsSchema.put("additionalProperties", false);

        schema.putArray("required").add("recommendations");
        schema.put("additionalProperties", false);

        ObjectNode format = objectMapper.createObjectNode();
        format.put("type", "json_schema");
        format.put("name", "sidequest_recommendations");
        format.put("strict", true);
        format.set("schema", schema);

        ObjectNode text = objectMapper.createObjectNode();
        text.set("format", format);
        return text;
    }

    private String extractOutputText(JsonNode root) {
        JsonNode output = root.path("output");
        if (output.isArray()) {
            for (JsonNode item : output) {
                JsonNode content = item.path("content");
                if (content.isArray()) {
                    for (JsonNode contentItem : content) {
                        if (contentItem.hasNonNull("text")) {
                            return contentItem.path("text").asText();
                        }
                    }
                }
            }
        }

        if (root.hasNonNull("output_text")) {
            return root.path("output_text").asText();
        }

        throw new IllegalStateException("OpenAI response did not contain structured output text");
    }

    private List<RecommendationResponse> parseRecommendations(JsonNode recommendationsNode, List<Place> candidates, int limit) {
        Map<UUID, Place> byId = candidates.stream().collect(java.util.stream.Collectors.toMap(
                Place::getId,
                place -> place,
                (left, right) -> left,
                LinkedHashMap::new));

        List<RecommendationResponse> results = new ArrayList<>();
        if (recommendationsNode.isArray()) {
            for (JsonNode item : recommendationsNode) {
                if (results.size() >= limit) {
                    break;
                }
                UUID placeId = UUID.fromString(item.path("placeId").asText(""));
                Place place = byId.get(placeId);
                if (place == null) {
                    continue;
                }
                results.add(new RecommendationResponse(
                        place.getId(),
                        item.path("reason").asText("A strong fit for the current browse."),
                        item.path("score").asDouble(place.getRating().doubleValue()),
                        PlaceResponse.from(place)));
            }
        }

        if (results.isEmpty()) {
            return fallbackRecommendations(candidates, limit, "The model did not return usable recommendations.");
        }

        return results;
    }

    private List<RecommendationResponse> fallbackRecommendations(List<Place> candidates, int limit, String reasonPrefix) {
        return candidates.stream()
                .limit(limit)
                .map(place -> new RecommendationResponse(
                        place.getId(),
                        reasonPrefix + " " + buildFallbackReason(place),
                        place.getRating().doubleValue(),
                        PlaceResponse.from(place)))
                .toList();
    }

    private String buildFallbackReason(Place place) {
        String status = place.isOpenNow() ? "open now" : "a good option for later";
        return "It is " + status + ", in " + place.getNeighborhood() + ", and sits in the " + place.getCategory().name().toLowerCase(Locale.ROOT) + " category.";
    }

    private Map<String, Object> candidateSummary(Place place) {
        Map<String, Object> candidate = new LinkedHashMap<>();
        candidate.put("placeId", place.getId().toString());
        candidate.put("name", place.getName());
        candidate.put("category", place.getCategory().name());
        candidate.put("neighborhood", place.getNeighborhood());
        candidate.put("description", place.getDescription());
        candidate.put("rating", place.getRating());
        candidate.put("priceTier", place.getPriceTier());
        candidate.put("openNow", place.isOpenNow());
        return candidate;
    }

    private String buildCacheKey(String query, PlaceCategory category, boolean openNowOnly, int limit) {
        return String.join("|",
                query == null ? "" : query.trim().toLowerCase(Locale.ROOT),
                category == null ? "ALL" : category.name(),
                Boolean.toString(openNowOnly),
                Integer.toString(limit));
    }

    private record CacheEntry(List<RecommendationResponse> value, Instant createdAt) {
        private CacheEntry(List<RecommendationResponse> value) {
            this(value, Instant.now());
        }

        private boolean isExpired() {
            return Instant.now().isAfter(createdAt.plus(CACHE_TTL));
        }
    }

    private void increment(String meterName) {
        meterRegistry.counter(meterName).increment();
    }
}
