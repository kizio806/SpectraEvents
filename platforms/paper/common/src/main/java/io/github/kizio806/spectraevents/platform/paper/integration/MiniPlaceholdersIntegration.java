package io.github.kizio806.spectraevents.platform.paper.integration;

import io.github.miniplaceholders.api.MiniPlaceholders;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import org.bukkit.Bukkit;

public final class MiniPlaceholdersIntegration {
  private MiniPlaceholdersIntegration() {}

  public static TagResolver getGlobalResolver() {
    try {
      if (Bukkit.getPluginManager().isPluginEnabled("MiniPlaceholders")) {
        return MiniPlaceholders.getGlobalPlaceholders();
      }
    } catch (NoClassDefFoundError | Exception ignored) {
      // Plugin API unavailable or value not applicable — fall through
    }
    return TagResolver.empty();
  }

  public static MiniMessage getMiniMessage() {
    return createMiniMessage(getGlobalResolver());
  }

  static MiniMessage createMiniMessage(TagResolver externalPlaceholders) {
    return MiniMessage.builder()
        .tags(TagResolver.resolver(StandardTags.defaults(), externalPlaceholders))
        .build();
  }
}
