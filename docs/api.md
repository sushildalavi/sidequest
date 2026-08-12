# API

Most routes are read/write JSON endpoints backed by the demo profile when `X-Profile-Key` is omitted.

## Health

- `GET /api/v1/health`

## Places

- `GET /api/v1/places`
- `GET /api/v1/places/{placeId}`

## Saved places

- `GET /api/v1/saved`
- `PUT /api/v1/saved/{placeId}`
- `DELETE /api/v1/saved/{placeId}`

Header:

- `X-Profile-Key` — optional; defaults to `demo`

## Plans

- `GET /api/v1/plans`
- `POST /api/v1/plans`

Header:

- `X-Profile-Key` — optional; defaults to `demo`

Create-plan body:

```json
{
  "title": "Coffee and cliffs",
  "notes": "A gentle loop",
  "placeIds": ["..."]
}
```
