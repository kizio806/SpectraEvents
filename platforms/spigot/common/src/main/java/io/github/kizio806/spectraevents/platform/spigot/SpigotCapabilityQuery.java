package io.github.kizio806.spectraevents.platform.spigot;

import io.github.kizio806.spectraevents.application.port.PlatformCapability;
import io.github.kizio806.spectraevents.platform.bukkit.common.BukkitCapabilityQuery;

public final class SpigotCapabilityQuery extends BukkitCapabilityQuery {

  public SpigotCapabilityQuery() {
    super("Spigot");
  }

  @Override
  public boolean hasCapability(PlatformCapability capability) {
    if (capability == PlatformCapability.REGION_SCHEDULING) {
      return false; // Spigot does not support Folia-style region scheduling natively
    }
    if (capability == PlatformCapability.ADVENTURE_NATIVE) {
      return false; // Spigot does not implement Adventure directly on Player
    }
    // Assume other features (DISPLAY_ENTITIES, INTERACTION_ENTITIES, CUSTOM_ITEMS, GUI) are
    // supported on 26.1–26.4.1
    return true;
  }
}
