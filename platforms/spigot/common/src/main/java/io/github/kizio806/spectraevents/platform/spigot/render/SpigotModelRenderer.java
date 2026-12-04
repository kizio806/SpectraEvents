package io.github.kizio806.spectraevents.platform.spigot.render;

import io.github.kizio806.spectraevents.application.model.runtime.RenderedModelHandle;
import io.github.kizio806.spectraevents.core.visual.model.TextAssetRef;
import io.github.kizio806.spectraevents.platform.bukkit.compat.BukkitPlatformBridge;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.CustomItemProvider;
import io.github.kizio806.spectraevents.platform.bukkit.render.AbstractBukkitModelRenderer;
import java.util.List;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;

/**
 * Production Spigot platform renderer implementing ModelRendererPort using Bukkit Display &
 * Interaction APIs.
 */
public class SpigotModelRenderer extends AbstractBukkitModelRenderer {

  public SpigotModelRenderer(Plugin plugin, CustomItemProvider customItemProvider) {
    super(plugin, customItemProvider);
  }

  public SpigotModelRenderer(Plugin plugin) {
    this(plugin, null);
  }

  @Override
  protected void configureTextDisplay(TextDisplay entity, TextAssetRef textRef) {
    if (textRef.text() != null && !textRef.text().isBlank()) {
      String legacy =
          LegacyComponentSerializer.legacySection()
              .serialize(MiniMessage.miniMessage().deserialize(textRef.text()));
      BukkitPlatformBridge.setText(entity, legacy, null, null);
    }
  }

  @Override
  protected void applyTransformTeleports(
      RenderedModelHandle handle, List<Entity> entities, Location newLoc) {
    for (Entity entity : entities) {
      entity.teleport(newLoc);
    }
  }
}
