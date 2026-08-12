# Runbook

## Local development

1. Install dependencies with `npm install`.
2. Start the backend.
3. Start the frontend.
4. Open the Angular app in the browser.

## Commands

- `npm install`
- `npm run backend:run`
- `npm run frontend:serve`
- `npm run check`
- `npm run backend:test`
- `npm run frontend:test`
- `npm run frontend:build`
- `./scripts/dev.sh`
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

## Expected demo state

When the backend starts successfully, the seeded dataset should include:

- 48 places
- 8 saved demo places for `X-Profile-Key: demo`
- 5 demo trip plans for `X-Profile-Key: demo`
