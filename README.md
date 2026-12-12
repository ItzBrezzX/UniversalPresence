# UniversalPresence

Premium Minecraft presence & player analytics platform.

**Author: KingBrezz** · v1.0.0 · MIT

Support: Bukkit / Spigot / Paper / Purpur / Folia — Minecraft **1.21.11**, Java **21**.

## Build via GitHub Actions

Push this repository to GitHub. Actions will:
1. Install Java 21 + Maven.
2. Run `mvn -f plugin/pom.xml -B package`.
3. Upload `UniversalPresence-1.0.0.jar` as a workflow artifact.

Download it from **Actions → build → Artifacts**.

## Build locally

```bash
cd plugin
mvn package
# target/UniversalPresence-1.0.0.jar
```

## Features

- Local web dashboard at `http://127.0.0.1:8090` when the plugin is installed.
- Optional public web dashboard via configuration and an HTTPS reverse proxy.
- Player profiles and 3D skin viewer (skinview3d).
- Playtime, blocks, combat, movement and optional Vault economy statistics.
- REST API v1 and optional Discord bot commands.
- SQLite WAL storage and configurable retention.
- Buyer-configurable through `config.yml` and `.env`.

See `docs/` for installation, security and API details.
