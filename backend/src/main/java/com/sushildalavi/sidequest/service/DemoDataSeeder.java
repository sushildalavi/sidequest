package com.sushildalavi.sidequest.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sushildalavi.sidequest.domain.Place;
import com.sushildalavi.sidequest.domain.PlaceCategory;
import com.sushildalavi.sidequest.repository.PlaceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final String DEMO_PROFILE = "demo";
    private static final int TARGET_PLACE_COUNT = 48;

    private final PlaceRepository placeRepository;
    private final TripPlanningService tripPlanningService;

    public DemoDataSeeder(PlaceRepository placeRepository, TripPlanningService tripPlanningService) {
        this.placeRepository = placeRepository;
        this.tripPlanningService = tripPlanningService;
    }

    @Override
    public void run(String... args) {
        seedPlaces();
        Map<String, Place> placesBySlug = loadPlacesBySlug();
        seedSavedPlaces(placesBySlug);
        seedPlans(placesBySlug);
    }

    private void seedPlaces() {
        long existingCount = placeRepository.count();
        if (existingCount >= TARGET_PLACE_COUNT) {
            return;
        }

        for (PlaceSeed seed : extraPlaces()) {
            placeRepository.findBySlug(seed.slug()).orElseGet(() -> placeRepository.save(seed.toPlace()));
        }
    }

    private Map<String, Place> loadPlacesBySlug() {
        Map<String, Place> placesBySlug = new HashMap<>();
        for (Place place : placeRepository.findAll()) {
            placesBySlug.put(place.getSlug(), place);
        }
        return placesBySlug;
    }

    private void seedSavedPlaces(Map<String, Place> placesBySlug) {
        if (!tripPlanningService.listSavedPlaces(DEMO_PROFILE).isEmpty()) {
            return;
        }

        for (String slug : List.of(
                "docklands-museum",
                "ridge-trail-outlook",
                "sunset-ramen-house",
                "harbor-reset-studio",
                "ferry-light-cafe",
                "north-beach-press",
                "mission-arcade",
                "bayview-botanica")) {
            Place place = placesBySlug.get(slug);
            if (place != null) {
                tripPlanningService.savePlace(DEMO_PROFILE, place.getId());
            }
        }
    }

    private void seedPlans(Map<String, Place> placesBySlug) {
        if (!tripPlanningService.listPlans(DEMO_PROFILE).isEmpty()) {
            return;
        }

        createPlan("Slow morning circuit", "Coffee, a gallery stop, and a simple lunch.", placesBySlug,
                "mission-brew-lab",
                "north-beach-press",
                "ferry-light-cafe",
                "docklands-museum");

        createPlan("Golden hour loop", "Scenic views, dinner, and a nightcap.", placesBySlug,
                "ridge-trail-outlook",
                "sunset-ramen-house",
                "civic-after-dark");

        createPlan("Low-key neighborhood day", "Vintage browsing with a calm finish.", placesBySlug,
                "noe-valley-vintage",
                "hayes-valley-kitchen",
                "harbor-reset-studio");

        createPlan("Museum and market sweep", "A full day of exhibits, lunch, and a slow end-of-day stroll.", placesBySlug,
                "docklands-museum",
                "civic-archive-lab",
                "market-mkt",
                "duboce-delight");

        createPlan("Night mode sampler", "A compact after-dark route with drinks, games, and vinyl.", placesBySlug,
                "mission-arcade",
                "soma-signal",
                "noe-valley-microcinema",
                "sunset-supper-club");
    }

    private void createPlan(String title, String notes, Map<String, Place> placesBySlug, String... slugs) {
        List<UUID> placeIds = java.util.Arrays.stream(slugs)
                .map(placesBySlug::get)
                .filter(java.util.Objects::nonNull)
                .map(Place::getId)
                .toList();
        if (placeIds.isEmpty()) {
            return;
        }

        tripPlanningService.createPlan(DEMO_PROFILE, title, notes, placeIds);
    }

    private List<PlaceSeed> extraPlaces() {
        return List.of(
                new PlaceSeed("ferry-light-cafe", "Ferry Light Cafe", PlaceCategory.CAFE,
                        "A bright harbor cafe for espresso, reading, and an unhurried start near the water.",
                        "Ferry Building", 37.795200, -122.393900, 4.8, 2, true),
                new PlaceSeed("north-beach-press", "North Beach Press", PlaceCategory.CAFE,
                        "A newspaper-lined corner cafe with strong drip coffee and room to work for an hour.",
                        "North Beach", 37.800200, -122.407100, 4.7, 2, true),
                new PlaceSeed("sunset-supper-club", "Sunset Supper Club", PlaceCategory.FOOD,
                        "Comfort-food tasting menus with a quiet room, generous pacing, and a local produce focus.",
                        "Inner Sunset", 37.763500, -122.466500, 4.7, 3, true),
                new PlaceSeed("mission-arcade", "Mission Arcade", PlaceCategory.NIGHTLIFE,
                        "Retro pinball, low lighting, and a late-night crowd that stays for one more round.",
                        "Mission District", 37.759600, -122.415200, 4.6, 2, true),
                new PlaceSeed("presidio-panoramas", "Presidio Panoramas", PlaceCategory.OUTDOORS,
                        "A broad overlook with water views, shaded trails, and space to slow down.",
                        "Presidio", 37.798500, -122.466900, 4.8, 1, true),
                new PlaceSeed("hayes-valley-kitchen", "Hayes Valley Kitchen", PlaceCategory.FOOD,
                        "Seasonal plates, a sharp lunch menu, and a dining room that feels calm even when busy.",
                        "Hayes Valley", 37.776900, -122.424100, 4.6, 3, true),
                new PlaceSeed("potrero-creative-hall", "Potrero Creative Hall", PlaceCategory.MUSEUM,
                        "A small rotating exhibit space for design, community talks, and local maker showcases.",
                        "Potrero Hill", 37.759000, -122.406600, 4.5, 2, true),
                new PlaceSeed("bayview-botanica", "Bayview Botanica", PlaceCategory.WELLNESS,
                        "A plant-filled wellness studio with breathwork sessions, recovery beds, and tea service.",
                        "Bayview", 37.729700, -122.391600, 4.5, 3, true),
                new PlaceSeed("russian-hill-reading-room", "Russian Hill Reading Room", PlaceCategory.PARK,
                        "A tiny terrace garden with benches, shade, and just enough quiet to reset your head.",
                        "Russian Hill", 37.801100, -122.420000, 4.4, 1, true),
                new PlaceSeed("marina-saltwalk", "Marina Saltwalk", PlaceCategory.OUTDOORS,
                        "A breezy waterfront promenade with long sightlines and a good place to end an evening walk.",
                        "Marina", 37.803700, -122.435200, 4.6, 1, true),
                new PlaceSeed("civic-archive-lab", "Civic Archive Lab", PlaceCategory.MUSEUM,
                        "An exhibition lab for civic history, data stories, and small local archives.",
                        "Civic Center", 37.779700, -122.414900, 4.4, 2, true),
                new PlaceSeed("richmond-tea-garden", "Richmond Tea Garden", PlaceCategory.CAFE,
                        "Loose-leaf tea, quiet tables, and a slow afternoon energy near the neighborhood edge.",
                        "Richmond", 37.778500, -122.479700, 4.5, 2, true),
                new PlaceSeed("noe-valley-microcinema", "Noe Valley Microcinema", PlaceCategory.NIGHTLIFE,
                        "A small-screen film house with curated shorts, post-show drinks, and a patient crowd.",
                        "Noe Valley", 37.751900, -122.432100, 4.5, 2, false),
                new PlaceSeed("market-mkt", "Market MKT", PlaceCategory.FOOD,
                        "A bright all-day food hall with quick lunch options and dependable coffee between stops.",
                        "Mid-Market", 37.781500, -122.408300, 4.4, 2, true),
                new PlaceSeed("south-beach-sweat", "South Beach Sweat", PlaceCategory.WELLNESS,
                        "Recovery pods, guided stretching, and a dependable reset between work and dinner.",
                        "South Beach", 37.788200, -122.390800, 4.4, 3, true),
                new PlaceSeed("duboce-delight", "Duboce Delight", PlaceCategory.PARK,
                        "A neighborhood green pocket for reading, quick lunches, and a softer reset in the afternoon.",
                        "Duboce Triangle", 37.769200, -122.434500, 4.4, 1, true),
                new PlaceSeed("gateway-gallery", "Gateway Gallery", PlaceCategory.MUSEUM,
                        "Contemporary art, local installations, and a small courtyard for visitors who want a quick cultural stop.",
                        "SoMa", 37.781000, -122.401900, 4.5, 2, true),
                new PlaceSeed("sunset-cycle-kitchen", "Sunset Cycle Kitchen", PlaceCategory.FOOD,
                        "An energetic noodle counter with a quick turnover and a menu built for repeat visits.",
                        "Sunset", 37.742800, -122.486000, 4.3, 2, true),
                new PlaceSeed("mission-lightbooks", "Mission Lightbooks", PlaceCategory.SHOPPING,
                        "A thoughtfully curated bookstore with a tiny print section and frequent local zines.",
                        "Mission District", 37.759900, -122.419100, 4.6, 2, true),
                new PlaceSeed("twin-peaks-tableau", "Twin Peaks Tableau", PlaceCategory.OUTDOORS,
                        "A dramatic lookout point with wide views and enough space for an easy picnic stop.",
                        "Twin Peaks", 37.752700, -122.446100, 4.7, 1, true),
                new PlaceSeed("chinatown-inkhouse", "Chinatown Inkhouse", PlaceCategory.SHOPPING,
                        "A small shop for paper goods, calligraphy tools, and gifts with more personality than polish.",
                        "Chinatown", 37.795800, -122.406300, 4.4, 2, true),
                new PlaceSeed("soma-signal", "SoMa Signal", PlaceCategory.NIGHTLIFE,
                        "A low-key listening bar with vinyl sets, precise cocktails, and a crowd that stays curious.",
                        "SoMa", 37.778400, -122.403300, 4.5, 3, true),
                new PlaceSeed("parkside-table", "Parkside Table", PlaceCategory.FOOD,
                        "A neighborhood dinner spot that favors generous portions, warm service, and a calm room.",
                        "Parkside", 37.738900, -122.489800, 4.5, 2, false),
                new PlaceSeed("bernal-bodylab", "Bernal Bodylab", PlaceCategory.WELLNESS,
                        "A movement studio with mobility sessions, recovery work, and a serious but welcoming tone.",
                        "Bernal Heights", 37.741400, -122.414500, 4.6, 3, true),
                new PlaceSeed("upper-haight-harbor", "Upper Haight Harbor", PlaceCategory.SHOPPING,
                        "A compact streetwear and vintage shop with local brands, rare finds, and good music.",
                        "Haight-Ashbury", 37.769700, -122.449100, 4.4, 2, true),
                new PlaceSeed("noe-valley-vintage", "Noe Valley Vintage", PlaceCategory.SHOPPING,
                        "A carefully edited vintage rack with denim, coats, and a surprisingly good soundtrack.",
                        "Noe Valley", 37.751100, -122.432900, 4.6, 2, true),
                new PlaceSeed("civic-after-dark", "Civic After Dark", PlaceCategory.NIGHTLIFE,
                        "An art-forward late bar with DJs, a low-volume room, and a crowd that arrives unhurried.",
                        "Civic Center", 37.779300, -122.418300, 4.5, 3, true),
                new PlaceSeed("golden-gate-grove", "Golden Gate Grove", PlaceCategory.PARK,
                        "A shaded grove with picnic tables, soft footing, and enough room to spend an afternoon.",
                        "Golden Gate Park", 37.769800, -122.486200, 4.7, 1, true),
                new PlaceSeed("bay-trail-bakeshop", "Bay Trail Bakeshop", PlaceCategory.CAFE,
                        "A neighborhood bakery with laminated pastries, strong coffee, and early-morning energy.",
                        "Dogpatch", 37.760400, -122.389600, 4.7, 2, true),
                new PlaceSeed("west-portal-wellness", "West Portal Wellness", PlaceCategory.WELLNESS,
                        "A small recovery studio with guided mobility classes and a quiet waiting area.",
                        "West Portal", 37.739900, -122.464600, 4.4, 3, true),
                new PlaceSeed("dogpatch-drafts", "Dogpatch Drafts", PlaceCategory.FOOD,
                        "A casual beer-and-bites room with happy-hour energy and a simple rotating menu.",
                        "Dogpatch", 37.764200, -122.387800, 4.4, 2, true),
                new PlaceSeed("alamo-arch", "Alamo Arch", PlaceCategory.OUTDOORS,
                        "A hilltop archway and lookout with a reliable skyline view and a bit of privacy.",
                        "Alamo Square", 37.777100, -122.433200, 4.6, 1, true),
                new PlaceSeed("sunset-society", "Sunset Society", PlaceCategory.NIGHTLIFE,
                        "A friendly listening lounge with balanced sound and a menu that favors classics.",
                        "Outer Sunset", 37.742000, -122.492200, 4.5, 3, false),
                new PlaceSeed("mission-mosaic-market", "Mission Mosaic Market", PlaceCategory.SHOPPING,
                        "A neighborhood market with artisan goods, snacks, and a dense but browsable layout.",
                        "Mission District", 37.754900, -122.418400, 4.5, 2, true),
                new PlaceSeed("russian-hill-rooftop", "Russian Hill Rooftop", PlaceCategory.OUTDOORS,
                        "A rooftop perch with a sweeping view and enough room for small groups to linger.",
                        "Russian Hill", 37.803300, -122.418900, 4.7, 2, true),
                new PlaceSeed("cafe-16th-street", "Cafe 16th Street", PlaceCategory.CAFE,
                        "A mellow all-day cafe with dependable breakfasts and a front table for people-watching.",
                        "Mission District", 37.765400, -122.420100, 4.4, 1, true),
                new PlaceSeed("forest-edge-studio", "Forest Edge Studio", PlaceCategory.WELLNESS,
                        "A guided sauna and stretch studio with a clean layout and no rush between sessions.",
                        "Inner Sunset", 37.761200, -122.479300, 4.5, 3, true),
                new PlaceSeed("harbor-lantern", "Harbor Lantern", PlaceCategory.FOOD,
                        "A harbor-side dinner room with warm lighting, well-paced service, and a simple menu.",
                        "Embarcadero", 37.799200, -122.398800, 4.6, 3, true),
                new PlaceSeed("valencia-vault", "Valencia Vault", PlaceCategory.SHOPPING,
                        "A tucked-away record and design shop with local art books and occasional pop-ups.",
                        "Valencia Corridor", 37.759100, -122.421900, 4.6, 2, true),
                new PlaceSeed("bayview-commons", "Bayview Commons", PlaceCategory.PARK,
                        "A wide community green with benches, shade, and space for a full reset.",
                        "Bayview", 37.725900, -122.386900, 4.4, 1, true),
                new PlaceSeed("potrero-pantry", "Potrero Pantry", PlaceCategory.FOOD,
                        "A small pantry-cafe hybrid with lunch bowls, pastries, and very efficient service.",
                        "Potrero Hill", 37.759900, -122.399700, 4.5, 2, true),
                new PlaceSeed("inner-sunset-station", "Inner Sunset Station", PlaceCategory.MUSEUM,
                        "A train-side local history exhibit with artifacts, photos, and an easy 20-minute visit.",
                        "Inner Sunset", 37.763900, -122.470900, 4.3, 1, true),
                new PlaceSeed("embarcadero-echo", "Embarcadero Echo", PlaceCategory.OUTDOORS,
                        "A harbor overlook with wind, water, and a broad horizon that makes short walks feel longer.",
                        "Embarcadero", 37.799900, -122.394800, 4.6, 1, true)
        );
    }

    private record PlaceSeed(
            String slug,
            String name,
            PlaceCategory category,
            String description,
            String neighborhood,
            double latitude,
            double longitude,
            double rating,
            int priceTier,
            boolean openNow) {

        Place toPlace() {
            return new Place(
                    slug,
                    name,
                    category,
                    description,
                    neighborhood,
                    BigDecimal.valueOf(latitude),
                    BigDecimal.valueOf(longitude),
                    BigDecimal.valueOf(rating),
                    priceTier,
                    openNow,
                    Instant.now());
        }
    }
}
