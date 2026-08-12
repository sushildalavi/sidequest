# Runbook

## Local development

1. Start the backend.
2. Start the frontend.
3. Open the Angular app in the browser.

## Commands

- `npm run backend:run`
- `npm run frontend:serve`
- `npm run check`
- `./scripts/verify.sh`

## Ports

- Backend: `8080`
- Frontend: `4200`

## Health check

- `GET /api/v1/health`

## Known good paths

- `GET /api/v1/places`
- `GET /api/v1/saved`
- `GET /api/v1/plans`
