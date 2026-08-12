import { CommonModule } from '@angular/common';
import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  ViewChild,
  computed,
  effect,
  inject,
  signal
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import * as L from 'leaflet';

import { SidequestApiService } from './sidequest-api.service';
import { Place, PlaceCategory, Recommendation, TripPlan } from './sidequest-api.types';

type FilterCategory = PlaceCategory | 'ALL';
type LocationStatus = 'idle' | 'requesting' | 'ready' | 'error';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App implements AfterViewInit, OnDestroy {
  private readonly api = inject(SidequestApiService);

  @ViewChild('mapHost') private mapHost?: ElementRef<HTMLDivElement>;

  private map: L.Map | null = null;
  private placeMarkers = new Map<string, L.CircleMarker>();
  private routeLayer: L.LayerGroup | null = null;
  private accuracyLayer: L.LayerGroup | null = null;
  private fitRequested = true;

  readonly categories: readonly FilterCategory[] = [
    'ALL',
    'CAFE',
    'FOOD',
    'PARK',
    'MUSEUM',
    'SHOPPING',
    'NIGHTLIFE',
    'OUTDOORS',
    'WELLNESS'
  ];

  readonly query = signal('');
  readonly selectedCategory = signal<FilterCategory>('ALL');
  readonly openNowOnly = signal(false);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly places = signal<Place[]>([]);
  readonly savedPlaces = signal<Place[]>([]);
  readonly plans = signal<TripPlan[]>([]);
  readonly recommendations = signal<Recommendation[]>([]);
  readonly activePlaceId = signal<string | null>(null);
  readonly selectedPlanIds = signal<string[]>([]);
  readonly planTitle = signal('Saturday orbit');
  readonly planNotes = signal('Coffee, one scenic stop, then a relaxed dinner.');
  readonly statusMessage = signal<string | null>(null);
  readonly busyPlaceId = signal<string | null>(null);
  readonly submittingPlan = signal(false);
  readonly userLocation = signal<L.LatLngLiteral | null>(null);
  readonly userAccuracyMeters = signal<number | null>(null);
  readonly locationStatus = signal<LocationStatus>('idle');

  readonly savedPlaceIds = computed(() => new Set(this.savedPlaces().map((place) => place.id)));
  readonly selectedPlaces = computed(() => {
    const byId = new Map(this.places().map((place) => [place.id, place] as const));
    return this.selectedPlanIds()
      .map((placeId) => byId.get(placeId))
      .filter((place): place is Place => place !== undefined);
  });
  readonly activePlace = computed(() => {
    const activeId = this.activePlaceId();
    return this.places().find((place) => place.id === activeId) ?? this.savedPlaces().find((place) => place.id === activeId) ?? null;
  });
  readonly placesForDisplay = computed(() => {
    const location = this.userLocation();
    return [...this.places()].sort((left, right) => {
      if (!location) {
        return right.rating - left.rating;
      }

      const leftDistance = this.distanceKm(left, location);
      const rightDistance = this.distanceKm(right, location);
      if (leftDistance !== rightDistance) {
        return leftDistance - rightDistance;
      }

      return right.rating - left.rating;
    });
  });
  readonly nearestPlace = computed(() => {
    const location = this.userLocation();
    if (!location || this.places().length === 0) {
      return null;
    }

    return [...this.places()].sort((left, right) => this.distanceKm(left, location) - this.distanceKm(right, location))[0] ?? null;
  });
  readonly locationSummary = computed(() => {
    if (this.locationStatus() === 'requesting') {
      return 'Finding your location...';
    }
    if (this.locationStatus() === 'error') {
      return 'Location unavailable';
    }
    if (this.userLocation()) {
      return 'Using your live location';
    }
    return 'Centered on the place dataset';
  });

  readonly photoQuery = (place: Place): string =>
    `https://source.unsplash.com/featured/1200x800/?${encodeURIComponent(
      `${place.category.toLowerCase().replace(/_/g, ' ')} ${place.neighborhood} ${place.name}`
    )}&sig=${encodeURIComponent(place.slug)}`;

  constructor() {
    effect(() => {
      const request = {
        query: this.query(),
        category: this.selectedCategory(),
        openNowOnly: this.openNowOnly()
      };
      void this.reload(request);
    });
  }

  ngAfterViewInit(): void {
    this.initializeMap();
  }

  ngOnDestroy(): void {
    this.map?.remove();
    this.map = null;
    this.placeMarkers.clear();
    this.routeLayer = null;
    this.accuracyLayer = null;
  }

  selectCategory(category: FilterCategory): void {
    this.selectedCategory.set(category);
  }

  focusPlace(place: Place): void {
    this.activePlaceId.set(place.id);
    this.panToPlace(place);
    this.placeMarkers.get(place.id)?.openPopup();
  }

  toggleSelection(place: Place): void {
    const selection = new Set(this.selectedPlanIds());
    if (selection.has(place.id)) {
      selection.delete(place.id);
    } else {
      selection.add(place.id);
    }
    this.selectedPlanIds.set([...selection]);
    this.syncMap();
  }

  async toggleSaved(place: Place): Promise<void> {
    if (this.busyPlaceId()) {
      return;
    }

    this.busyPlaceId.set(place.id);
    try {
      const isSaved = this.savedPlaceIds().has(place.id);
      if (isSaved) {
        await firstValueFrom(this.api.unsavePlace(place.id));
        this.statusMessage.set(`${place.name} removed from saved places.`);
      } else {
        await firstValueFrom(this.api.savePlace(place.id));
        this.statusMessage.set(`${place.name} saved for later.`);
      }
      await this.reload(this.currentRequest());
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Something went wrong while updating saved places.');
    } finally {
      this.busyPlaceId.set(null);
    }
  }

  async createPlan(): Promise<void> {
    if (this.submittingPlan()) {
      return;
    }

    const placeIds = this.selectedPlanIds();
    if (placeIds.length === 0) {
      this.statusMessage.set('Pick at least one place before creating a plan.');
      return;
    }

    this.submittingPlan.set(true);
    try {
      const plan = await firstValueFrom(
        this.api.createPlan({
          title: this.planTitle().trim() || 'Untitled plan',
          notes: this.planNotes().trim(),
          placeIds
        }),
      );
      this.plans.update((existing) => [plan, ...existing]);
      this.selectedPlanIds.set([]);
      this.statusMessage.set(`Created "${plan.title}" with ${plan.stops.length} stops.`);
      this.planTitle.set('');
      this.planNotes.set('');
      await this.reload(this.currentRequest());
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Could not create the plan.');
    } finally {
      this.submittingPlan.set(false);
    }
  }

  async locateMe(): Promise<void> {
    if (!navigator.geolocation) {
      this.locationStatus.set('error');
      this.statusMessage.set('This browser does not support geolocation.');
      return;
    }

    this.locationStatus.set('requesting');

    navigator.geolocation.getCurrentPosition(
      (position) => {
        this.userLocation.set({
          lat: position.coords.latitude,
          lng: position.coords.longitude
        });
        this.userAccuracyMeters.set(position.coords.accuracy);
        this.locationStatus.set('ready');
        this.statusMessage.set('Location updated from your browser.');
        this.fitRequested = true;
        this.syncMap(true);
      },
      (error) => {
        this.locationStatus.set('error');
        this.userLocation.set(null);
        this.userAccuracyMeters.set(null);
        this.statusMessage.set(
          error.code === error.PERMISSION_DENIED
            ? 'Location access was denied in the browser.'
            : 'Could not determine your location right now.'
        );
      },
      {
        enableHighAccuracy: true,
        maximumAge: 60_000,
        timeout: 10_000
      },
    );
  }

  markerLabel(place: Place): string {
    const distance = this.distanceLabel(place);
    return distance ? `${place.name} · ${distance}` : place.name;
  }

  distanceLabel(place: Place): string | null {
    const location = this.userLocation();
    if (!location) {
      return null;
    }

    const km = this.distanceKm(place, location);
    const miles = km * 0.621371;
    if (miles < 0.75) {
      return `${Math.max(0.1, miles).toFixed(1)} mi away`;
    }

    return `${miles.toFixed(1)} mi away`;
  }

  placeDistance(place: Place): number | null {
    const location = this.userLocation();
    return location ? this.distanceKm(place, location) : null;
  }

  trackByPlaceId(_: number, place: Place): string {
    return place.id;
  }

  placePhotoUrl(place: Place): string {
    return this.photoQuery(place);
  }

  isSelected(place: Place): boolean {
    return this.selectedPlanIds().includes(place.id);
  }

  private currentRequest() {
    return {
      query: this.query(),
      category: this.selectedCategory(),
      openNowOnly: this.openNowOnly()
    };
  }

  private async reload(request: { query: string; category: FilterCategory; openNowOnly: boolean }): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      const [places, savedPlaces, plans, recommendations] = await Promise.all([
        firstValueFrom(this.api.listPlaces(request.query, request.category, request.openNowOnly)),
        firstValueFrom(this.api.listSavedPlaces()),
        firstValueFrom(this.api.listPlans()),
        firstValueFrom(this.api.listRecommendations(request.query, request.category, request.openNowOnly))
      ]);

      this.places.set(places);
      this.savedPlaces.set(savedPlaces);
      this.plans.set(plans);
      this.recommendations.set(recommendations);

      const activePlace = this.activePlaceId();
      const nextActive =
        activePlace && places.some((place) => place.id === activePlace)
          ? activePlace
          : places[0]?.id ?? savedPlaces[0]?.id ?? null;
      this.activePlaceId.set(nextActive);

      const selected = new Set(this.selectedPlanIds());
      const available = new Set(places.map((place) => place.id));
      this.selectedPlanIds.set([...selected].filter((placeId) => available.has(placeId)));

      this.fitRequested = true;
      this.syncMap(true);
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Could not load the Sidequest dashboard.');
    } finally {
      this.loading.set(false);
    }
  }

  private initializeMap(): void {
    const element = this.mapHost?.nativeElement;
    if (!element || this.map) {
      return;
    }

    this.map = L.map(element, {
      zoomControl: false,
      scrollWheelZoom: false,
      preferCanvas: true
    });

    L.control.zoom({ position: 'bottomright' }).addTo(this.map);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19
    }).addTo(this.map);

    queueMicrotask(() => {
      this.map?.invalidateSize();
      this.syncMap(true);
    });
  }

  private syncMap(fit = false): void {
    if (!this.map) {
      return;
    }

    this.placeMarkers.forEach((marker) => marker.remove());
    this.placeMarkers.clear();

    if (this.routeLayer) {
      this.routeLayer.remove();
      this.routeLayer = null;
    }

    if (this.accuracyLayer) {
      this.accuracyLayer.remove();
      this.accuracyLayer = null;
    }

    const boundsPoints: L.LatLngExpression[] = [];
    const selectedIds = new Set(this.selectedPlanIds());
    const activePlaceId = this.activePlaceId();

    for (const place of this.places()) {
      const isSaved = this.savedPlaceIds().has(place.id);
      const isSelected = selectedIds.has(place.id);
      const isActive = activePlaceId === place.id;
      const marker = L.circleMarker([place.latitude, place.longitude], {
        radius: isActive ? 9 : isSelected ? 8 : 7,
        color: isActive ? '#f2c879' : isSaved ? '#8fd1ff' : '#2c79ff',
        weight: 2,
        fillColor: isActive ? '#f2c879' : isSaved ? '#8fd1ff' : '#4f8cff',
        fillOpacity: isSelected ? 0.95 : 0.8
      });

      marker.bindPopup(`
        <strong>${place.name}</strong><br />
        ${place.neighborhood} · ${place.category}<br />
        ${place.openNow ? 'Open now' : 'Closed'}
      `);
      marker.on('click', () => this.focusPlace(place));
      marker.addTo(this.map);

      this.placeMarkers.set(place.id, marker);
      boundsPoints.push([place.latitude, place.longitude]);
    }

    const routeStops = this.selectedPlaces();
    if (routeStops.length >= 2) {
      this.routeLayer = L.layerGroup([
        L.polyline(
          routeStops.map((place) => [place.latitude, place.longitude]),
          {
            color: '#8fd1ff',
            weight: 4,
            opacity: 0.8,
            dashArray: '10 12'
          }
        )
      ]).addTo(this.map);
    }

    const location = this.userLocation();
    if (location) {
      const accuracy = this.userAccuracyMeters() ?? 120;
      this.accuracyLayer = L.layerGroup([
        L.circle([location.lat, location.lng], {
          radius: accuracy,
          color: '#8fd1ff',
          fillColor: '#8fd1ff',
          fillOpacity: 0.08,
          weight: 1
        }),
        L.circleMarker([location.lat, location.lng], {
          radius: 8,
          color: '#d8e7ff',
          weight: 2,
          fillColor: '#3f7cff',
          fillOpacity: 1
        }).bindPopup('Your live location')
      ]).addTo(this.map);

      boundsPoints.push([location.lat, location.lng]);
    }

    if ((fit || this.fitRequested) && boundsPoints.length > 0) {
      const bounds = L.latLngBounds(boundsPoints);
      if (bounds.isValid()) {
        this.map.fitBounds(bounds.pad(0.2), {
          animate: false,
          maxZoom: 14
        });
        this.fitRequested = false;
      }
    } else if (this.activePlace() && this.map.getZoom() < 13) {
      this.panToPlace(this.activePlace()!);
    }
  }

  private panToPlace(place: Place): void {
    if (!this.map) {
      return;
    }

    this.map.flyTo([place.latitude, place.longitude], Math.max(this.map.getZoom(), 14), {
      animate: true,
      duration: 0.45
    });
  }

  private distanceKm(place: Place, location: L.LatLngLiteral): number {
    const toRadians = (value: number): number => (value * Math.PI) / 180;
    const earthRadiusKm = 6371;
    const deltaLat = toRadians(place.latitude - location.lat);
    const deltaLng = toRadians(place.longitude - location.lng);
    const originLat = toRadians(location.lat);
    const destinationLat = toRadians(place.latitude);

    const a =
      Math.sin(deltaLat / 2) ** 2 +
      Math.sin(deltaLng / 2) ** 2 * Math.cos(originLat) * Math.cos(destinationLat);

    return earthRadiusKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }
}
