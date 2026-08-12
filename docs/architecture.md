# Architecture

Sidequest is organized as a modular monolith.

The backend owns the discovery, saving, and planning flows. The frontend is a standalone Angular app that talks to the backend over JSON APIs.

## Local stack

- Angular frontend on `http://localhost:4200`
- Spring Boot backend on `http://localhost:8080`
- Postgres/PostGIS for durable place and plan data
- Redis for short-lived ranking and UI caches

## Build philosophy

- Keep contracts versioned.
- Keep the backend deployable as one artifact.
- Keep the frontend dumb about business rules.
- Favor small, reviewable commits.
