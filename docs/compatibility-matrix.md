# SpectraEvents — Compatibility Matrix

This document is the **canonical compatibility reference** for the SpectraEvents project across supported server software and Minecraft versions.

Last verified: **2026-12-18** | Verification toolchain: Gradle 9.8.2, OpenJDK 25.

---

## 1. Supported Server Distributions (Golden Packaging Invariant)

SpectraEvents produces **exactly two production JARs** built via `./gradlew build`:

| Distribution Family | Production Artifact | Target Server Platforms | Supported Minecraft Versions | Default Compile Target | Java Baseline | Status |
|---|---|---|---|---|---|---|
| **Paper Family** | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | **Paper**, **Purpur**, **Folia** | **26.4, 26.4.1 (MAIN)** · 26.1–26.3 (SUPPORT) | Paper 26.4.1 | **Java 25** | **Active (Primary)** |
| **Spigot Family** | `spectra-events-<base>-<range>-spigot-bukkit.jar` | **Spigot**, **CraftBukkit** | **26.4, 26.4.1 (MAIN)** · 26.1–26.3 (SUPPORT) | Spigot 26.4.1 | **Java 25** | **Active** |

---

## 2. Server Runtime Matrix & Verification Results

Every declared combination of server runtime and Minecraft version is compiled, probed, tested, and verified in automated CI and release qualification workflows (`scripts/runtime-smoke/runtime_workflow.py`):

| # | Server Platform | Platform Family | Minecraft Version | Tier | Production Artifact | Scheduling Model | Verification Status |
|---|---|---|---|---|---|---|---|
| 1 | **Paper** | Paper | **26.4.1** | **MAIN** | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 2 | **Paper** | Paper | **26.4** | **MAIN** | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 3 | **Paper** | Paper | **26.3** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 4 | **Paper** | Paper | **26.2** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 5 | **Paper** | Paper | **26.1.x** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 6 | **Purpur** | Paper | **26.4** | **MAIN** | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 7 | **Purpur** | Paper | **26.3** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 8 | **Purpur** | Paper | **26.2** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 9 | **Purpur** | Paper | **26.1.x** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Asynchronous task scheduler | **VERIFIED (PASS)** |
| 10 | **Folia** | Paper | **26.3** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Regional multithreading (`RegionTaskScheduler`) | **VERIFIED (PASS)** |
| 11 | **Folia** | Paper | **26.2** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Regional multithreading (`RegionTaskScheduler`) | **VERIFIED (PASS)** |
| 12 | **Folia** | Paper | **26.1.x** | SUPPORT | `spectra-events-<base>-<range>-paper-purpur-folia.jar` | Regional multithreading (`RegionTaskScheduler`) | **VERIFIED (PASS)** |
| 13 | **Spigot** | Spigot | **26.4.1** | **MAIN** | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 14 | **Spigot** | Spigot | **26.4** | **MAIN** | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 15 | **Spigot** | Spigot | **26.3** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 16 | **Spigot** | Spigot | **26.2** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 17 | **Spigot** | Spigot | **26.1.x** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 18 | **CraftBukkit** | Spigot | **26.4.1** | **MAIN** | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 19 | **CraftBukkit** | Spigot | **26.4** | **MAIN** | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 20 | **CraftBukkit** | Spigot | **26.3** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 21 | **CraftBukkit** | Spigot | **26.2** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |
| 22 | **CraftBukkit** | Spigot | **26.1.x** | SUPPORT | `spectra-events-<base>-<range>-spigot-bukkit.jar` | Primary server thread scheduler | **VERIFIED (PASS)** |

---

## 3. Java Runtime & Bytecode Requirements

- **Platform Server Runtime:** **Java 25** (`java -version`) is strictly required to execute the plugin distributions on Paper, Purpur, Folia, Spigot, and CraftBukkit servers.
- **Platform-Neutral Baseline:** Core domain (`spectraevents-core`) and application orchestration (`spectraevents-application`) compile against **Java 21** bytecode level with zero Minecraft API imports.

---

## 4. Folia Architecture & Regional Threading

Folia builds for Minecraft 26.1–26.3 are supported natively by the Paper distribution artifact (`spectra-events-<base>-<range>-paper-purpur-folia.jar`):

- **Automatic Bootstrap Detection:** SpectraEvents automatically probes server brand information via `ServerBuildInfo` at enable time and activates `PaperRegionTaskScheduler`.
- **Region Scheduling:** All tick-bound operations (Display entity transforms, interaction hitbox registration, location-based zone triggers) execute through Folia's region scheduler, bound to the chunk coordinates of the active event.
- **Scoreboard Limitation Graceful Fallback:** Folia deliberately leaves standard Bukkit scoreboards unsupported across separate regions. When Folia is detected, SpectraEvents automatically falls back to BossBar HUD alerts for event phase and objective notifications.
- **Zero Global Thread Assumptions:** The engine contains no global singletons or assumptions of a single server main thread, guaranteeing safe execution in concurrent regional tick loops.
