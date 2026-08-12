import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

import { SidequestApiService } from './sidequest-api.service';
import { Place, PlaceCategory, Recommendation, TripPlan } from './sidequest-api.types';

type FilterCategory = PlaceCategory | 'ALL';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private readonly api = inject(SidequestApiService);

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

  readonly savedPlaceIds = computed(() => new Set(this.savedPlaces().map((place) => place.id)));
  readonly selectedPlaces = computed(() => {
    const selected = new Set(this.selectedPlanIds());
    return this.places().filter((place) => selected.has(place.id));
  });
  readonly activePlace = computed(() => {
    const activeId = this.activePlaceId();
    return this.places().find((place) => place.id === activeId) ?? this.savedPlaces().find((place) => place.id === activeId) ?? null;
  });
  readonly mapBounds = computed(() => {
    const points = this.places();
    if (points.length === 0) {
      return null;
    }

    const latitudes = points.map((place) => place.latitude);
    const longitudes = points.map((place) => place.longitude);

    return {
      minLat: Math.min(...latitudes),
      maxLat: Math.max(...latitudes),
      minLng: Math.min(...longitudes),
      maxLng: Math.max(...longitudes)
    };
  });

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

  selectCategory(category: FilterCategory): void {
    this.selectedCategory.set(category);
  }

  toggleSelection(place: Place): void {
    const selection = new Set(this.selectedPlanIds());
    if (selection.has(place.id)) {
      selection.delete(place.id);
    } else {
      selection.add(place.id);
    }
    this.selectedPlanIds.set([...selection]);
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

  markerStyle(place: Place): Record<string, string> {
    const bounds = this.mapBounds();
    if (!bounds) {
      return { left: '50%', top: '50%' };
    }

    const width = Math.max(bounds.maxLng - bounds.minLng, 0.0001);
    const height = Math.max(bounds.maxLat - bounds.minLat, 0.0001);
    const left = ((place.longitude - bounds.minLng) / width) * 100;
    const top = (1 - (place.latitude - bounds.minLat) / height) * 100;

    return {
      left: `${Math.min(92, Math.max(8, left))}%`,
      top: `${Math.min(88, Math.max(12, top))}%`
    };
  }

  trackByPlaceId(_: number, place: Place): string {
    return place.id;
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
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Could not load the Sidequest dashboard.');
    } finally {
      this.loading.set(false);
    }
  }
}
