# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Security & Stability
- Hardened SQLite durability (`PRAGMA foreign_keys=ON`, `busy_timeout=5000`, `synchronous=NORMAL`, schema `v10` keyed timer deadlines, unconditional 6-table cleanup on removal), atomic CAS combat/hit state updates, and post-commit cache publication.
- Enforced Folia region-thread ownership across entity removal, world reconciliation, player inventory/ground loot actions, and Spigot sync dispatch `EventInstanceId` propagation.
- Replaced hand-rolled JSON/hex/URI parsing in update and Modrinth delivery adapters with Gson, RFC 8259 JSON escaping, and strict SHA-1/SHA-512/URI validation.
- Added pure-Java ShadowJAR relocations in Paper and Spigot distributions and signed tag / release-gate / changelog pre-flight checks in `scripts/release/release.sh`.

### Fixed
- Fixed `ResourceRole.INTERACTION_HITBOX`-only damage cancellation so living event mobs take normal vanilla damage.
- Fixed all five official `.spectra.zip` bundles (`airdrop`, `boss-portal`, `meteor`, `metin`, `pinata`), multi-channel animation compilation, `PING_PONG` loop reversal/cue boundaries, and `SemVer` build-metadata comparison.
- Aligned Spigot `plugin.yml`, command permissions, HUD legacy formatting, `TextDisplay` MiniMessage conversion, and async off-thread command execution with Paper.

## [1.0.0]

### Added
- **Initial Release of SpectraEvents**: Next-generation, data-driven 3D event engine for Paper, Purpur, Folia, and Spigot servers.
- **Synchronized Versioning Architecture**: Synchronized Semantic Versioning with Minecraft compatibility build metadata (`1.0.0+mc26.x`).
- **Standardized Multi-Platform Distribution Artifacts**: Dedicated distribution JAR outputs for `spectra-events-1.0.0-mc26.x-paper-purpur-folia.jar` and `spectra-events-1.0.0-mc26.x-spigot-bukkit.jar`.
- **Purely Event-Driven 3D Kernel**: High-performance, data-driven event execution with customizable YAML definitions for Metin, Meteor, Airdrop, Piñata, and Boss Portal.
- **Folia Multithreading**: Native Folia region multithreading support via `RegionTaskScheduler` with zero data races.
- **Full Platform & Integration Parity**: Seamless third-party plugin integration (Vault, LuckPerms, WorldGuard, PlaceholderAPI, Nexo, Oraxen, ItemsAdder) across both Paper and Spigot.
- **Interactive Admin GUI**: Comprehensive 17-screen administrative interface with session navigation, pagination, and administration subcommands.
- **High-Fidelity Client Resource Packs**: Version-specific client resource pack delivery for Minecraft 26.1, 26.2, and 26.3.
- **Strict Quality & Testing Standards**: Spotless formatting, ArchUnit architectural boundaries, and extensive test coverage.
