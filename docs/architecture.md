# Architecture

Sidequest is organized as a modular monolith.

The backend owns the discovery, saving, and planning flows. The frontend is a standalone Angular app that talks to the backend over JSON APIs and renders the map experience with Leaflet.

```mermaid
flowchart LR
  browser["Angular dashboard"] --> proxy["Angular dev proxy"]
  proxy --> api["Spring Boot API"]
  api --> db["H2 by default or Postgres via Docker Compose"]
  api --> cache["Redis via Docker Compose"]
  api --> seed["Seeded place catalog"]
```

## Local stack

- Angular frontend on `http://localhost:4200`
- Spring Boot backend on `http://localhost:8080`
- H2 in-memory database for the default local path
- Optional Postgres/PostGIS and Redis services in `infra/docker-compose.yml`

## Build philosophy

- Keep contracts versioned.
- Keep the backend deployable as one artifact.
- Keep the frontend dumb about business rules.
- Favor small, reviewable commits.
- Prefer honest seeded demo data over empty shell screens.
