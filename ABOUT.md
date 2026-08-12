# About Sidequest

Sidequest is a neighborhood-first discovery app. It helps users browse places, save spots worth revisiting, and assemble quick trip plans without turning the experience into a heavyweight itinerary builder.

## Product intent

- Keep discovery fast and visual.
- Make saved places feel lightweight and easy to recover.
- Make trip planning feel playful without losing structure.
- Show enough seeded data that the app feels alive on first load.

## Design principles

- Useful over decorative.
- Clear hierarchy over visual noise.
- Real map interactions over fake map screenshots.
- Small, reviewable changes over sprawling rewrites.

## Current demo shape

- 48 seeded places
- 8 saved demo places
- 5 demo trip plans

## Stack

- Backend: Spring Boot
- Frontend: Angular
- Map rendering: Leaflet
- Local database: H2 by default
- Optional local services: Postgres/PostGIS and Redis through Docker Compose

## Where to look next

- [README.md](./README.md)
- [docs/architecture.md](./docs/architecture.md)
- [docs/api.md](./docs/api.md)
- [docs/runbook.md](./docs/runbook.md)
