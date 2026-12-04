package io.github.kizio806.spectraevents.platform.spigot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Verifies metadata, dependency, and permission parity between Paper and Spigot plugin.yml files.
 */
class PluginYmlParityContractTest {

  @Test
  void spigotAndPaperPluginYmlMaintainPermissionAndMetadataParity() throws IOException {
    Path root = Path.of("").toAbsolutePath();
    while (root != null && !Files.exists(root.resolve("distributions"))) {
      root = root.getParent();
    }
    assertNotNull(root, "Could not locate repository root containing distributions/");

    Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
    Map<?, ?> paper =
        yaml.load(
            Files.readString(root.resolve("distributions/paper/src/main/resources/plugin.yml")));
    Map<?, ?> spigot =
        yaml.load(
            Files.readString(root.resolve("distributions/spigot/src/main/resources/plugin.yml")));

    assertEquals("POSTWORLD", paper.get("load"));
    assertEquals("POSTWORLD", spigot.get("load"));
    assertEquals(paper.get("website"), spigot.get("website"));

    List<?> paperSoft = (List<?>) paper.get("softdepend");
    List<?> spigotSoft = (List<?>) spigot.get("softdepend");
    assertNotNull(paperSoft);
    assertNotNull(spigotSoft);
    assertTrue(
        paperSoft.containsAll(
            List.of(
                "PlaceholderAPI",
                "WorldGuard",
                "Vault",
                "LuckPerms",
                "Nexo",
                "Oraxen",
                "ItemsAdder",
                "MiniPlaceholders")));
    assertTrue(
        spigotSoft.containsAll(
            List.of(
                "PlaceholderAPI",
                "WorldGuard",
                "Vault",
                "LuckPerms",
                "Nexo",
                "Oraxen",
                "ItemsAdder")));

    Map<?, ?> paperPerms = (Map<?, ?>) paper.get("permissions");
    Map<?, ?> spigotPerms = (Map<?, ?>) spigot.get("permissions");
    assertNotNull(paperPerms);
    assertNotNull(spigotPerms);
    assertEquals(paperPerms.keySet(), spigotPerms.keySet());
  }
}
