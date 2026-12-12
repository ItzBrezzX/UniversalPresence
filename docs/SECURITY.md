# Security
- Admin token auto, tidak pernah di halaman publik.
- Local web loopback by default.
- Public web butuh config eksplisit + HTTPS reverse proxy.
- Rate limit per IP, CORS allowlist, nosniff.
- Tidak mengumpulkan IP/koordinat/inventory/chat. Opt-out dihormati.
- SQLite WAL async; tidak ada DB di main thread.
