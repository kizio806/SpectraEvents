package io.github.kizio806.spectraevents.platform.spigot.asset.delivery;

import io.github.kizio806.spectraevents.application.asset.AssetTargetProfile;
import io.github.kizio806.spectraevents.application.asset.delivery.PlayerResourcePackService;
import io.github.kizio806.spectraevents.application.asset.delivery.ResourcePackDescriptor;
import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.platform.bukkit.asset.delivery.AbstractBukkitPlayerResourcePackAdapter;
import io.github.kizio806.spectraevents.platform.bukkit.compat.BukkitPlatformBridge;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

/** Spigot player resource pack delivery adapter with safe platform compatibility dispatch. */
public class SpigotPlayerResourcePackAdapter extends AbstractBukkitPlayerResourcePackAdapter {

  public SpigotPlayerResourcePackAdapter(
      PlayerResourcePackService service,
      String pluginVersion,
      AssetTargetProfile profile,
      String sourceConfigId,
      LocaleCatalog locales) {
    super(service, pluginVersion, profile, sourceConfigId, locales);
  }

  @Override
  protected void sendResourcePack(Player player, ResourcePackDescriptor pack) {
    byte[] hashBytes = hexStringToByteArray(pack.sha1());
    String prompt = renderLegacy(service.getPrompt());
    BukkitPlatformBridge.sendResourcePack(
        player, pack.url(), hashBytes, prompt, service.isRequired(), null);
  }

  @Override
  protected void kickPlayer(Player player, String message) {
    BukkitPlatformBridge.kickPlayer(player, renderLegacy(message), null, null);
  }

  private String renderLegacy(String raw) {
    if (raw == null || raw.isBlank()) {
      return raw;
    }
    return LegacyComponentSerializer.legacySection()
        .serialize(MiniMessage.miniMessage().deserialize(raw));
  }
}
