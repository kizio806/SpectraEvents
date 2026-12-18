# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.0]

### Added
- **Initial Production Release of SpectraEvents**: Next-generation, data-driven 3D event engine for Paper, Purpur, Folia, Spigot, and CraftBukkit servers.
- **Minecraft 26.4 & 26.4.1 (MAIN) + 26.1.x–26.3 (SUPPORT)**: Unified `1.0.0+mc26.x` distribution compiled against Paper/Spigot `26.4.1` on Java 25 (`api-version: '26.1'`), supporting `26.4.1` and `26.4` as primary targets alongside `26.1`, `26.1.1`, `26.1.2`, `26.2`, and `26.3`.
- **Standardized Multi-Platform Distribution Artifacts**: Dedicated distribution JAR outputs for `spectra-events-1.0.0-mc26.x-paper-purpur-folia.jar` and `spectra-events-1.0.0-mc26.x-spigot-bukkit.jar`.
- **Purely Event-Driven 3D Kernel**: High-performance, data-driven event execution with customizable YAML definitions for Metin, Meteor, Airdrop, Piñata, and Boss Portal.
- **Folia Multithreading**: Native Folia region multithreading support via `RegionTaskScheduler` (Folia `26.1`–`26.3`) with zero data races.
- **Full Platform & Integration Parity**: Seamless third-party plugin integration (Vault, LuckPerms, WorldGuard, PlaceholderAPI, Nexo, Oraxen, ItemsAdder) across both Paper and Spigot.
- **Interactive Admin GUI**: Comprehensive 17-screen administrative interface with session navigation, pagination, and administration subcommands.
- **High-Fidelity Client Resource Packs**: Deterministic version-specific client resource packs for Minecraft `26.1`, `26.2`, `26.3`, and `26.4` / `26.4.1` (`PROFILE_26_4`, format `104.0`).
- **Strict Quality & Testing Standards**: Spotless formatting, Checkstyle, PMD, SpotBugs, ErrorProne, ArchUnit architectural boundaries, and >=90% instruction coverage.
