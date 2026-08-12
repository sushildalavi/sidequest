# Sidequest

Sidequest is a local discovery and trip-planning product for exploring places, saving favorites, and assembling lightweight itineraries. The repo contains a Spring Boot backend, an Angular frontend, API contracts, and supporting docs so the whole stack can be run, tested, and reviewed from one checkout.

## What ships in this repo

- a real place catalog with seeded demo data
- save and unsave flows for a demo profile
- trip plan creation and listing
- a Leaflet-based map experience in the frontend
- local API and UI tests
- Docker Compose support for Postgres/PostGIS and Redis when you want a fuller local stack

## Quick start

```bash
npm install
npm run backend:run
```

In a second terminal:

```bash
npm run frontend:serve
```

Then open the app at `http://localhost:4200`.

## Useful commands

- `npm run backend:test` runs the Spring Boot test suite
- `npm run frontend:test` runs the Angular test suite
- `npm run frontend:build` verifies the production frontend bundle
- `npm run check` runs both backend and frontend tests
- `./scripts/dev.sh` starts backend and frontend together
- `./scripts/verify.sh` runs the full local verification loop

## Configuration

The backend reads environment variables from `.env` when present.

Common settings:

- `OPENAI_API_KEY`
- `OPENAI_MODEL` — defaults to `gpt-4o-mini`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`

See `.env.example` for the expected shape.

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

Saved-place and plan routes use the `X-Profile-Key` header, which defaults to the demo profile when omitted.

## Local data

The backend seeds a large demo catalog on startup so the app feels populated immediately.

Current seeded demo shape:

- 48 places
- 8 saved places
- 5 trip plans

## Repository layout

- `backend/` Spring Boot API, persistence, demo data seeding, and tests
- `frontend/` Angular app, map UI, and browser-facing tests
- `contracts/` OpenAPI contract
- `docs/` architecture, API, and runbook notes
- `infra/` local service definitions
- `scripts/` helper scripts

## Production hygiene

- `main` is the default delivery branch.
- Keep commits small and descriptive.
- Run the backend and frontend tests before pushing.
- Prefer updating docs alongside code so the repo stays self-explanatory.
