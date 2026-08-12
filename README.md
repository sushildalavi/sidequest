# Sidequest

Sidequest is a local discovery and trip-planning app built as a Spring Boot backend and Angular frontend in one repository.

## Quick start

- `npm run backend:run` starts the API on `http://localhost:8080`
- `npm run frontend:serve` starts the UI on `http://localhost:4200`
- `npm run check` runs the backend and frontend test suites

## Repository layout

- `backend/` Spring Boot API, persistence, and tests
- `frontend/` Angular dashboard and browser-facing tests
- `contracts/` API definitions
- `docs/` architecture notes and runbooks
- `infra/` local service definitions
- `scripts/` helper scripts

## Notes

- The backend starts with seeded place data.
- The frontend talks to the local backend directly.
- All commits are made on `main`.
