import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';

import { CreatePlanRequest, Place, PlaceCategory, Recommendation, SavedPlace, TripPlan } from './sidequest-api.types';

const API_BASE_URL = '/api/v1';
const PROFILE_HEADER = new HttpHeaders({ 'X-Profile-Key': 'demo' });

@Injectable({ providedIn: 'root' })
export class SidequestApiService {
  private readonly http = inject(HttpClient);

  listPlaces(query: string, category: PlaceCategory | 'ALL', openNowOnly: boolean): Observable<Place[]> {
    let params = new HttpParams();
    if (query.trim()) {
      params = params.set('q', query.trim());
    }
    if (category !== 'ALL') {
      params = params.set('category', category);
    }
    if (openNowOnly) {
      params = params.set('openNowOnly', 'true');
    }

    return this.http.get<Place[]>(`${API_BASE_URL}/places`, { params });
  }

  listSavedPlaces(): Observable<Place[]> {
    return this.http.get<SavedPlace[]>(`${API_BASE_URL}/saved`, { headers: PROFILE_HEADER }).pipe(
      map((items) => items.map((item) => item.place)),
    );
  }

  savePlace(placeId: string): Observable<void> {
    return this.http.put<void>(`${API_BASE_URL}/saved/${placeId}`, null, { headers: PROFILE_HEADER });
  }

  unsavePlace(placeId: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/saved/${placeId}`, { headers: PROFILE_HEADER });
  }

  listPlans(): Observable<TripPlan[]> {
    return this.http.get<TripPlan[]>(`${API_BASE_URL}/plans`, { headers: PROFILE_HEADER });
  }

  createPlan(request: CreatePlanRequest): Observable<TripPlan> {
    return this.http.post<TripPlan>(`${API_BASE_URL}/plans`, request, { headers: PROFILE_HEADER });
  }

  listRecommendations(query: string, category: PlaceCategory | 'ALL', openNowOnly: boolean, limit = 4): Observable<Recommendation[]> {
    let params = new HttpParams().set('limit', limit.toString());
    if (query.trim()) {
      params = params.set('q', query.trim());
    }
    if (category !== 'ALL') {
      params = params.set('category', category);
    }
    if (openNowOnly) {
      params = params.set('openNowOnly', 'true');
    }

    return this.http.get<Recommendation[]>(`${API_BASE_URL}/recommendations`, { params });
  }
}
