package io.github.kizio806.spectraevents.adapter.storage.sqlite;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class StorageSqliteArchitectureTest {
  private static final JavaClasses ADAPTER_CLASSES =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("io.github.kizio806.spectraevents.adapter.storage.sqlite");

  @Test
  void adapterDoesNotDependOnMinecraftPlatforms() {
    noClasses()
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "org.bukkit..",
            "org.spigotmc..",
            "net.md_5.bungee..",
            "io.papermc.paper..",
            "com.destroystokyo.paper..",
            "net.minecraft..",
            "org.spongepowered..",
            "io.github.kizio806.spectraevents.platform..")
        .check(ADAPTER_CLASSES);
  }
}
