# 🌌 SpectraEvents

[![CI Status](https://github.com/kizio806/SpectraEvents/actions/workflows/ci.yml/badge.svg)](https://github.com/kizio806/SpectraEvents/actions/workflows/ci.yml)
[![SonarCloud Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=kizio806_SpectraEvents&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=kizio806_SpectraEvents)
[![Codecov Coverage](https://codecov.io/gh/kizio806/SpectraEvents/graph/badge.svg)](https://codecov.io/gh/kizio806/SpectraEvents)
[![GitHub Release](https://img.shields.io/github/v/release/kizio806/SpectraEvents?sort=semver&logo=github)](https://github.com/kizio806/SpectraEvents/releases)
[![Modrinth Assets](https://img.shields.io/badge/Modrinth-SpectraEvents%20Assets-00AF5C?logo=modrinth)](https://modrinth.com/resourcepack/spectraevents-assets)
[![License: MPL 2.0](https://img.shields.io/badge/License-MPL_2.0-blue.svg)](LICENSE)
[![Platform: Paper](https://img.shields.io/badge/Platform-Paper%2026.1--26.4.1-blue?logo=paper)](https://papermc.io/)
[![Platform: Purpur](https://img.shields.io/badge/Platform-Purpur%2026.1--26.4-purple)](https://purpurmc.org/)
[![Platform: Folia](https://img.shields.io/badge/Platform-Folia%2026.1--26.3-cyan)](https://papermc.io/software/folia)
[![Platform: Spigot](https://img.shields.io/badge/Platform-Spigot%2026.1--26.4.1-orange)](https://www.spigotmc.org/)

**SpectraEvents** is a high-performance, data-driven 3D event engine for modern Minecraft servers. Rather than hardcoding static mini-games, SpectraEvents empowers server operators and creators to author dynamic, multiplayer world encounters entirely through declarative YAML definitions, smooth Blockbench 3D display entities, and deterministic phase state machines.

---

## 📖 Table of Contents

- [Features](#features)
- [Architectural Highlights](#architectural-highlights)
- [Supported Platforms & Distributions](#supported-platforms--distributions)
- [Installation & Quick Start](#installation--quick-start)
- [Official Reference Presets](#official-reference-presets)
- [Operator Commands & Permissions](#operator-commands--permissions)
- [Asset Delivery & Resource Pack](#asset-delivery--resource-pack)
- [Building from Source](#building-from-source)
- [Documentation & Wiki](#documentation--wiki)
- [License](#license)

---

## ✨ Features

- 🪐 **Data-Driven Event Architecture:** Compose complete world events using modular YAML definitions—phases, triggers, conditions, actions, and limits—without writing a single line of Java code.
- 🧊 **Real-Time 3D Blockbench Engine:** Render, translate, and animate complex 3D models using vanilla Minecraft display entities and interaction hitboxes. Zero client-side mods required.
- ⚡ **Multi-Platform & Regional Threading:** Engineered for modern Paper, Purpur, Spigot, and CraftBukkit, plus native regional multithreading on Folia across **Minecraft 26.4 / 26.4.1 (MAIN)** and **26.1.x–26.3 (SUPPORT)**. Free of global singletons, service locators, NMS, or reflection hacks.
- 💾 **Transactional Mailbox & Crash Recovery:** Fully persistent SQLite runtime state. Offline player rewards are stored in transactional mailboxes; active event instances seamlessly reconcile and recover upon server restarts.
- 🕒 **Timezone-Calibrated Schedules:** Schedule recurring world events with timezone precision, Cron expressions, and parameter overrides (`schedules.yml`).
- 📦 **Automated Modrinth Asset CDN:** Official resource-pack bundles are version-matched and delivered securely via Modrinth CDN with SHA-1 checksum validation, or hosted independently on custom server URLs.
- 🛡️ **Operator Diagnostic Doctor:** Comprehensive health diagnostics (`/spectraevents doctor`, `/spectraevents status`, `/spectraevents definition validate`) with actionable error codes and file path diagnostics.

---

## 🏛️ Architectural Highlights

SpectraEvents follows strict **Hexagonal Architecture (Ports and Adapters)**:

- **`spectraevents-core`:** Pure platform-neutral domain model (event lifecycle state machine, components, phases, triggers, conditions, rewards). Has zero dependencies on Bukkit, Paper, Spigot, or NMS.
- **`spectraevents-application`:** Use cases, configuration parsers, YAML compiler, validation diagnostics, scheduling orchestrators, and port definitions.
- **`adapters/`:** Pluggable infrastructure adapters (SQLite storage, HTTP update checkers, Blockbench asset parsing, resource-pack delivery).
- **`platforms/`:** Platform adapters bridging Paper and Spigot server runtimes with the domain layer.
- **`distributions/`:** Packaged deployment artifacts targeting specific server families (`paper` and `spigot`).

Dependency flow is strictly unidirectional: `platform -> application -> core`.

---

## 📦 Supported Platforms & Distributions

SpectraEvents targets **Java 25** for server execution (platform-neutral code targets Java 21), governed by our synchronized [Release Management & Versioning Policy](docs/releases.md). We produce two distinct distribution artifacts:

| Distribution JAR | Target Server Families | Minecraft Compatibility | Notes |
| :--- | :--- | :---: | :--- |
| **`spectra-events-<base>-<range>-paper-purpur-folia.jar`** | **Paper**, **Purpur**, **Folia** | **26.4, 26.4.1 (MAIN)** · 26.1–26.3 (SUPPORT) (`mc26.x`) | Full feature set, asynchronous chunk loading, native Adventure MiniMessage, Folia regional multithreading via `RegionTaskScheduler`, and Admin GUI. |
| **`spectra-events-<base>-<range>-spigot-bukkit.jar`** | **Spigot**, **CraftBukkit** | **26.4, 26.4.1 (MAIN)** · 26.1–26.3 (SUPPORT) (`mc26.x`) | Dedicated Spigot task scheduling, Spigot PDC persistence keys, Bukkit Admin GUI, and modular administration subcommands. |

> [!IMPORTANT]
> Install **exactly one** matching JAR in your server's `plugins/` directory. Do not substitute the Paper artifact for Spigot or vice-versa.

---

## 📥 Installation & Quick Start

### 1. Prerequisites
- Minecraft server running **Paper 26.1–26.4.1**, **Purpur 26.1–26.4**, **Folia 26.1–26.3**, or **Spigot 26.1–26.4.1**.
- **Java 25 runtime** (`java -version`).
- *(Optional)* [PlaceholderAPI](https://placeholderapi.com/) for leaderboard and event status placeholders.

### 2. First Installation
1. Download the latest distribution JAR (`spectra-events-<base>-<range>-paper-purpur-folia.jar` or `spectra-events-<base>-<range>-spigot-bukkit.jar`) from [GitHub Releases](https://github.com/kizio806/SpectraEvents/releases).
2. Place the JAR into your server's `plugins/` folder.
3. Start the server. SpectraEvents will create:
   ```text
   plugins/SpectraEvents/
   ├── config.yml              # Primary server configuration
   ├── schedules.yml           # Automated cron event schedules
   ├── spectraevents.db        # SQLite persistence database
   ├── events/                 # Active event definitions
   │   └── presets/            # Shipped reference templates (Meteor, Metin, etc.)
   ├── assets/                 # Custom Blockbench models and bundles
   └── locales/                # Language localization files
   ```
4. Copy a reference definition from `events/presets/` into `events/` and give it a unique `id` if creating a variant.
5. Validate the definition and reload:
   ```bash
   /spectraevents definition validate
   /spectraevents definition reload
   ```
6. Run the diagnostic doctor and launch your first event:
   ```bash
   /spectraevents doctor
   /spectraevents event start <definition-id>
   ```

---

## 🎮 Official Reference Presets

SpectraEvents ships with five production-ready reference presets located in `events/presets/`:

| Preset | Description | Key Mechanics Demonstrated |
| :--- | :--- | :--- |
| **Meteor** | A blazing celestial rock crashes from the sky into the world. | Falling animation, impact particle shockwave, multi-stage damage thresholds, area loot drops. |
| **Airdrop** | A supply crate parachutes slowly from cloud level down to the terrain. | Slow-fall display entity physics, smoke beacon flare, interactive loot chest with auto-despawn timer. |
| **Metin** | A cursed stone spawns hostile waves of aggressive mobs as its health depletes. | Health-gated phase transitions, mob spawning actions, bossbar countdown, top-damager reward distribution. |
| **Piñata** | A suspended festive piñata bursts into celebratory fireworks and bouncing loot. | Hit-count triggers, sound action chains, physical item drops scattered within a radial zone. |
| **Boss Portal** | An ominous rift opens, summoning an elite encounter with custom phase shifts. | Boss summon actions, dynamic area restriction boundaries, phase transition conditions, podium awards. |

> [!NOTE]
> Presets are generic event definitions showcasing the engine's capabilities—not hardcoded plugin subsystems. You can customize, copy, or replace them entirely.

---

## ⌨️ Operator Commands & Permissions

All commands use the base command `/spectraevents` (aliases: `/se`, `/events`). Permissions are nested under `spectraevents.*`:

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/spectraevents status` | `spectraevents.status` | Displays engine status, active instances, and runtime metrics. |
| `/spectraevents doctor` | `spectraevents.admin` | Performs complete system diagnostics and environment checks. |
| `/spectraevents event list` | `spectraevents.event.list` | Lists all active and running event instances across worlds. |
| `/spectraevents event start <id>` | `spectraevents.event.start` | Spawns a new instance of the specified event definition. |
| `/spectraevents event stop <uuid>` | `spectraevents.event.stop` | Immediately cancels and despawns an active event instance. |
| `/spectraevents event inspect <uuid>` | `spectraevents.event.inspect` | Displays detailed runtime state, current phase, and participants. |
| `/spectraevents definition list` | `spectraevents.definition.list` | Lists all compiled and loaded event definitions. |
| `/spectraevents definition validate` | `spectraevents.definition.validate` | Validates YAML definitions and reports compiler diagnostics. |
| `/spectraevents definition reload` | `spectraevents.definition.reload` | Hot-reloads definition files from disk without restarting. |
| `/spectraevents schedule list\|reload` | `spectraevents.schedule` | Inspects active cron schedules or reloads `schedules.yml`. |
| `/spectraevents rewards list\|claim` | `spectraevents.rewards` | Inspects or claims pending rewards from the personal mailbox. |
| `/spectraevents rewards reconcile` | `spectraevents.admin` | Reconciles interrupted or pending mailbox claims. |
| `/spectraevents admin` | `spectraevents.admin.gui` | Opens the interactive administrative GUI. |

---

## 🎨 Asset Delivery & Resource Pack

SpectraEvents supports delivering custom 3D models and textures through client resource packs:

- **Modrinth Asset CDN:** Official resource packs are published to Modrinth project [`spectraevents-assets`](https://modrinth.com/resourcepack/spectraevents-assets) (ID: `Rg1nw8IW`).
- **Private Server Hosting:** Operators hosting custom Blockbench models can configure direct HTTP URLs (`ManualUrlResourcePackSource`).
- **Default Delivery:** Automatic resource-pack prompt delivery is **disabled by default** (`enabled: false`) until configured by an administrator.

For complete setup instructions, see the [Assets & Resource Packs Guide](docs/wiki/Assets-and-Resource-Packs.md).

---

## 🛠️ Building from Source

### Prerequisites
- **JDK 25** installed and set as `JAVA_HOME`.
- **Git**

### Build & Verification Commands
```bash
# Clone the repository
git clone https://github.com/kizio806/SpectraEvents.git
cd SpectraEvents

# Format source code
./gradlew spotlessApply

# Run test suites, architecture contracts, and static analysis
./gradlew check

# Build release distribution JARs
./gradlew build
```

Compiled JARs will be located in:
- `distributions/paper/build/libs/spectra-events-<base>-<range>-paper-purpur-folia.jar`
- `distributions/spigot/build/libs/spectra-events-<base>-<range>-spigot-bukkit.jar`

---

## 📚 Wiki & Documentation

For in-depth guides and developer documentation, visit our wiki and reference docs:

- **[GitHub Wiki](https://github.com/kizio806/SpectraEvents/wiki)**
  - [Wiki Home](docs/wiki/Home.md)
  - [Installation Guide](docs/wiki/Installation.md)
  - [Platform Compatibility](docs/wiki/Compatibility.md)
  - [Commands & Permissions](docs/wiki/Commands-and-Permissions.md)
  - [Official Events Guide](docs/wiki/Official-Events.md)
  - [Event Authoring Guide](docs/wiki/Event-Authoring.md)
  - [Assets & Resource Packs](docs/wiki/Assets-and-Resource-Packs.md)
  - [Operations & Recovery](docs/wiki/Operations-and-Recovery.md)
  - [Known Limitations](docs/wiki/Known-Limitations.md)
- **Technical Documentation & Governance:**
  - [Architecture Assessment](docs/architecture.md)
  - [Development Guidelines](docs/development.md)
  - [Installation Guide](docs/installation.md)
  - [Full Compatibility Matrix](docs/compatibility-matrix.md)
  - [Releases Guide](docs/releases.md)
  - [Modrinth Publishing Guide](docs/modrinth.md)
  - [Troubleshooting & FAQ](docs/troubleshooting.md)
  - [Support Policy](SUPPORT.md)
  - [Contributing Guidelines](CONTRIBUTING.md)
  - [Code of Conduct](CODE_OF_CONDUCT.md)
  - [Security Policy](SECURITY.md)
  - [Changelog](CHANGELOG.md)
  - [AI Guidelines & Architecture Manual](AGENTS.md)

---

## 📜 License

SpectraEvents is licensed under the [Mozilla Public License 2.0 (MPL-2.0)](LICENSE).
