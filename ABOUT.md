# About Sidequest

Sidequest is a polished local discovery and trip-planning experience built for people who want to find places fast, save the good ones, and assemble a simple route without losing momentum.

It is intentionally lightweight in the right places and opinionated in the right places:

- lightweight for browsing and saving
- opinionated about layout, map usage, and seeded demo data
- practical about the local development stack

## Product feel

The goal is to make the app feel alive on first open.

That means:

- a real map, not a fake screenshot
- enough seeded places to explore without empty states everywhere
- clear cards, filters, and geography
- a demo profile that works out of the box
- copy that sounds like a product, not scaffolding

## What the repo is optimized for

- fast local iteration
- clear backend and frontend boundaries
- useful automated checks
- documentation that reads like a product brief, not a changelog

## Current demo shape

- 48 seeded places
- 8 saved demo places
- 5 demo trip plans

## Stack

- Backend: Spring Boot
- Frontend: Angular
- Map layer: Leaflet
- Local database: H2 by default
- Optional local services: Postgres/PostGIS and Redis through Docker Compose

## Short version

Sidequest is trying to feel like a real product that just happens to be in a repo, not a repo that is trying to pretend it is a product.
