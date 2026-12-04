package io.github.kizio806.spectraevents.platform.bukkit.lifecycle;

import io.github.kizio806.spectraevents.application.config.DataDirectoryLayout;
import io.github.kizio806.spectraevents.application.config.locale.FileSystemLocaleLoader;
import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.CustomItemProvider;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.ItemsAdderItemProvider;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.NexoItemProvider;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.OraxenItemProvider;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Shared bootstrap assembly helpers across Paper and Spigot composition roots. */
public final class BukkitBootstrapSupport {
  private BukkitBootstrapSupport() {}

  public static DataDirectoryLayout prepareDataDirectory(Path dataDirectory) {
    Objects.requireNonNull(dataDirectory, "dataDirectory");
    try {
      return DataDirectoryLayout.prepare(dataDirectory);
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not prepare the SpectraEvents data directory", exception);
    }
  }

  public static LocaleCatalog loadLocaleCatalog(DataDirectoryLayout dataLayout) {
    Objects.requireNonNull(dataLayout, "dataLayout");
    try {
      return new FileSystemLocaleLoader(dataLayout.root())
          .loadConfiguredCatalog(dataLayout.configFile());
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not prepare the SpectraEvents locale catalog", exception);
    }
  }

  public static CustomItemProvider defaultCustomItemProvider() {
    return CustomItemProvider.composite(
        List.of(new NexoItemProvider(), new OraxenItemProvider(), new ItemsAdderItemProvider()));
  }
}
