# REST API v1
Auth: `Authorization: Bearer <admin-token>` untuk admin routes. Public routes mengikuti `privacy`.

- GET /api/v1/health
- GET /api/v1/server/status
- GET /api/v1/server/players
- GET /api/v1/server/activity
- GET /api/v1/player/:uuid   (admin full; public lookup jika diizinkan)
- GET /api/v1/leaderboard?metric=playtime|blocks|kills|kd|distance
- GET /api/v1/economy        (admin)
- GET/POST /api/v1/config    (admin)
- POST /api/v1/admin/purge   (admin)

Errors: 400 invalid_uuid, 401 unauthorized, 403 hidden/private, 404 not_found, 429 rate_limited, 500 internal.
