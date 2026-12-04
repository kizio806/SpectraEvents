pluginManagement {
    includeBuild("build-logic")
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2") {
            name = "MavenCentralMirror"
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2") {
            name = "MavenCentralMirror"
        }
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/") {
            name = "PaperMC"
            content {
                includeGroup("io.papermc.paper")
                includeGroup("com.mojang")
                includeGroup("net.md-5")
            }
        }
        maven("https://maven.enginehub.org/repo/") { name = "EngineHub" }
        maven("https://repo.extendedclip.com/content/repositories/placeholderapi/") { name = "PAPI" }
        maven("https://jitpack.io") { name = "JitPack" }
        maven("https://repo.oraxen.com/releases") { name = "Oraxen" }
        maven("https://repo.nexomc.com/releases") { name = "Nexo" }
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") { name = "Spigot" }
    }
}

rootProject.name = "SpectraEvents"

include(
    "spectraevents-core",
    "spectraevents-application",
    "adapters:storage-sqlite",
    "adapters:update-http",
    "adapters:assets-blockbench",
    "adapters:assets-delivery",
    "platforms:bukkit",
    "platforms:paper:common",
    "platforms:spigot:common",
    "distributions:paper",
    "distributions:spigot",
)
