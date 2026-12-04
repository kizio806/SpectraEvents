package io.github.kizio806.spectraevents.platform.bukkit.integration;

import io.github.kizio806.spectraevents.application.execution.EventRuntimeStateStore;
import io.github.kizio806.spectraevents.application.integration.IntegrationInitializationContext;
import io.github.kizio806.spectraevents.application.integration.PlatformIntegrationModule;
import io.github.kizio806.spectraevents.application.port.EventInstanceRepository;
import io.github.kizio806.spectraevents.core.event.runtime.EventLifecycleState;
import io.github.kizio806.spectraevents.platform.bukkit.util.BukkitPluginVersions;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public class PlaceholderAPIIntegration implements PlatformIntegrationModule {

  public PlaceholderAPIIntegration() {}

  @Override
  public String requiredPluginName() {
    return "PlaceholderAPI";
  }

  @Override
  public void initialize(IntegrationInitializationContext context) {
    try {
      Plugin self =
          Bukkit.getServer() != null && Bukkit.getPluginManager() != null
              ? Bukkit.getPluginManager().getPlugin("SpectraEvents")
              : null;
      String version = self != null ? BukkitPluginVersions.resolveVersion(self) : "1.0.0";
      EventRuntimeStateStore store =
          context.application() != null ? context.application().stateStore() : null;
      if (store != null) {
        new SpectraExpansion(store, version).register();
      } else {
        new SpectraExpansion(context.repository(), version).register();
      }
    } catch (NoClassDefFoundError | Exception exception) {
      context
          .logger()
          .warning("Could not register PlaceholderAPI integration: " + exception.getMessage());
    }
  }

  public static class SpectraExpansion extends PlaceholderExpansion {

    private final EventRuntimeStateStore stateStore;
    private final EventInstanceRepository repository;
    private final String pluginVersion;

    public SpectraExpansion(EventRuntimeStateStore stateStore) {
      this(stateStore, "1.0.0");
    }

    public SpectraExpansion(EventRuntimeStateStore stateStore, String pluginVersion) {
      this.stateStore = stateStore;
      this.repository = null;
      this.pluginVersion = pluginVersion != null ? pluginVersion : "1.0.0";
    }

    public SpectraExpansion(EventInstanceRepository repository) {
      this(repository, "1.0.0");
    }

    public SpectraExpansion(EventInstanceRepository repository, String pluginVersion) {
      this.stateStore = null;
      this.repository = repository;
      this.pluginVersion = pluginVersion != null ? pluginVersion : "1.0.0";
    }

    @Override
    public @NotNull String getIdentifier() {
      return "spectra";
    }

    @Override
    public @NotNull String getAuthor() {
      return "SpectraTeam";
    }

    @Override
    public @NotNull String getVersion() {
      return pluginVersion;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
      if (params.equalsIgnoreCase("active_count")) {
        if (stateStore != null) {
          return String.valueOf(stateStore.size());
        }
        if (repository != null) {
          long count =
              repository.findAll().stream()
                  .filter(i -> i.state() == EventLifecycleState.RUNNING)
                  .count();
          return String.valueOf(count);
        }
        return "0";
      }
      return null;
    }
  }
}
