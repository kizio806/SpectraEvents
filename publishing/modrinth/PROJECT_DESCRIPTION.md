# SpectraEvents

SpectraEvents is a data-driven 3D event engine for Minecraft servers. Administrators compose YAML
definitions from reusable phases, triggers, conditions, actions, models, animations, persistence,
rewards, and platform integrations instead of installing a separate hardcoded plugin for every
event.

## Highlights

- YAML-defined event lifecycle with source-aware validation.
- Native model and animation pipeline built around validated Blockbench projects.
- SQLite checkpoints, restart recovery, cleanup, and explicit reward reconciliation.
- Separate Paper-family and Spigot-family artifacts.
- Paper, Purpur, Folia, Spigot, and CraftBukkit compatibility tracked by exact tested rows.
- Six locale catalogs and operator diagnostics.

## Current release (`1.0.0+mc26.x`)

`1.0.0+mc26.x` ships the five official data-driven event bundles (`airdrop`, `boss-portal`,
`meteor`, `metin`, and `pinata`) built from the same reusable phases, triggers, conditions,
actions, models, animations, and durable SQLite reward mailbox available to custom definitions.

## Compatibility

Current server artifacts require Java 25 and target Minecraft `26.4 / 26.4.1 (MAIN)` and `26.1.x–26.3 (SUPPORT)` across Paper, Purpur,
Folia (26.1–26.3), Spigot, and CraftBukkit. Review the
[known limitations](https://github.com/kizio806/SpectraEvents/wiki/Known-Limitations) and the
compatibility matrix before deployment.

## Links

- [Wiki](https://github.com/kizio806/SpectraEvents/wiki)
- [Source code](https://github.com/kizio806/SpectraEvents)
- [Issue tracker](https://github.com/kizio806/SpectraEvents/issues)
- [License: MPL-2.0](https://github.com/kizio806/SpectraEvents/blob/main/LICENSE)
