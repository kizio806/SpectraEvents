import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification

plugins {
    id("spectraevents.java-library")
}

dependencies {
    api(project(":spectraevents-core"))
    implementation(libs.snakeyaml)

    testImplementation(libs.archunit.junit5)
}

val officialBundleSpecs =
    listOf(
        Triple("airdrop", "airdrop.yml", "airdrop_crate.bbmodel"),
        Triple("boss-portal", "boss-portal.yml", "boss_portal.bbmodel"),
        Triple("meteor", "meteor.yml", "meteor_core.bbmodel"),
        Triple("metin", "metin.yml", "metin_stone.bbmodel"),
        Triple("pinata", "pinata.yml", "pinata.bbmodel"),
    )

val officialBundleTasks =
    officialBundleSpecs.map { (bundleId, eventFile, modelFile) ->
        val taskSuffix =
            bundleId.split("-").joinToString("") { part ->
                part.replaceFirstChar { ch -> ch.uppercaseChar() }
            }
        tasks.register<Zip>("bundle${taskSuffix}Template") {
            group = "build"
            description = "Builds the bundled Spectra Bundle v1 $bundleId template."
            archiveFileName.set("$bundleId.spectra.zip")
            destinationDirectory.set(layout.buildDirectory.dir("generated/templates"))
            isPreserveFileTimestamps = false
            isReproducibleFileOrder = true
            from("src/main/spectra-bundles/$bundleId")
            from("src/main/resources/events") {
                include(eventFile)
                rename(eventFile, "event.yml")
            }
            from("src/main/resources/assets/source") {
                include(modelFile)
                into("models")
            }
        }
    }

tasks.named<ProcessResources>("processResources") {
    officialBundleTasks.forEach { bundleTask ->
        dependsOn(bundleTask)
        from(bundleTask) {
            into("templates")
        }
    }
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
                minimum = "0.85".toBigDecimal()
            }
        }
    }
}

tasks.named("check") {
    dependsOn(tasks.named("jacocoTestCoverageVerification"))
}
