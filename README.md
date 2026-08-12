# Sidequest

Sidequest is a map-first local discovery and trip-planning app. It helps people browse places, save favorites, and stitch those places into lightweight plans without making the experience feel like homework.

The repo ships as a Spring Boot backend and Angular frontend with seeded demo data, a real Leaflet map, browser tests, and a CI workflow that keeps the main branch honest.

## At a glance

| Area | What it does |
| --- | --- |
| Discovery | Browse a seeded catalog of places with ratings, categories, neighborhoods, and live map placement |
| Saving | Save and unsave places per profile |
| Planning | Build simple trip plans from selected places |
| Map UI | Explore the catalog visually with Leaflet and geographic context |
| Quality | Backend tests, frontend tests, frontend build, and GitHub Actions CI |

## How the app fits together

```mermaid
flowchart LR
  user["Person browsing Sidequest"] --> ui["Angular frontend"]
  ui --> map["Leaflet map + place cards"]
  ui --> api["Spring Boot JSON API"]
  api --> catalog["Seeded place catalog"]
  api --> saved["Saved places"]
  api --> plans["Trip plans"]
  api --> db["H2 locally or Postgres in a fuller stack"]
  api --> ai["OpenAI-powered recommendations"]
```

```mermaid
sequenceDiagram
  autonumber
  participant U as User
  participant F as Frontend
  participant A as API
  participant S as Services

  U->>F: Open the app
  F->>A: Load places
  A->>S: Read catalog + seed state
  S-->>A: Places, saved items, plans
  A-->>F: JSON payloads
  F-->>U: Render map, cards, and summary state
```

## What’s included

- A real place catalog instead of placeholder content
- Demo saved places and trip plans
- A Leaflet-powered map experience
- A compact API for browsing, saving, and planning
- OpenAPI contract and repo-level CI
- Compatibility guardrails so incompatible upgrades do not slip into the frontend

## Maintenance and support

This repository is kept intentionally small, so it stays easy to review and easy to trust.

- Run the backend and frontend checks before merging anything substantial.
- Keep behavior changes paired with documentation updates.
- Use short, specific commits.
- Treat the protected main branch as the release line.

## Quick start

```bash
npm install
npm run backend:run
```

In another terminal:

```bash
npm run frontend:serve
```

Then open `http://localhost:4200`.

## Useful commands

- `npm run backend:test`
- `npm run frontend:test`
- `npm run frontend:build`
- `npm run check`
- `./scripts/dev.sh`
- `./scripts/verify.sh`

## Configuration

The backend reads environment variables from `.env` when present.

Common settings:

- `OPENAI_API_KEY`
- `OPENAI_MODEL` — defaults to `gpt-4o-mini`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`

## API surface

Core endpoints:

- `GET /api/v1/health`
- `GET /api/v1/places`
- `GET /api/v1/places/{placeId}`
- `GET /api/v1/saved`
- `PUT /api/v1/saved/{placeId}`
- `DELETE /api/v1/saved/{placeId}`
- `GET /api/v1/plans`
- `POST /api/v1/plans`

The saved-place and plan routes use `X-Profile-Key`. If you omit it, the app falls back to the demo profile.

## Demo data

The startup seed keeps the app feeling alive on first load.

- 48 seeded places
- 8 saved demo places
- 5 demo trip plans

## Repository layout

- `backend/` Spring Boot API, persistence, demo seeding, and tests
- `frontend/` Angular UI, Leaflet map, and browser tests
- `contracts/` API contract
- `docs/` architecture, API, and runbook notes
- `infra/` local service definitions
- `scripts/` helper scripts

## Quality bar

The project is meant to stay easy to trust:

- main is protected in GitHub
- CI runs the backend and frontend checks
- dependency updates stay within what the frontend stack can actually support
- docs explain the product clearly and stay close to the current behavior
