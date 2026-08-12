export type PlaceCategory =
  | 'CAFE'
  | 'FOOD'
  | 'PARK'
  | 'MUSEUM'
  | 'SHOPPING'
  | 'NIGHTLIFE'
  | 'OUTDOORS'
  | 'WELLNESS';

export interface Place {
  id: string;
  slug: string;
  name: string;
  category: PlaceCategory;
  description: string;
  neighborhood: string;
  latitude: number;
  longitude: number;
  rating: number;
  priceTier: number;
  openNow: boolean;
}

export interface SavedPlace {
  place: Place;
}

export interface TripStop {
  id: string;
  stopOrder: number;
  stayMinutes: number;
  place: Place;
}

export interface TripPlan {
  id: string;
  title: string;
  notes: string | null;
  createdAt: string;
  stops: TripStop[];
}

export interface CreatePlanRequest {
  title: string;
  notes?: string;
  placeIds: string[];
}

export interface Recommendation {
  placeId: string;
  reason: string;
  score: number;
  place: Place;
}
