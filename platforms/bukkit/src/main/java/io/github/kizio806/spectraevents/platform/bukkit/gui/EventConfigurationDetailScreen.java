package io.github.kizio806.spectraevents.platform.bukkit.gui;

import io.github.kizio806.spectraevents.application.config.DurationText;
import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.application.config.registry.EventDefinitionRegistry;
import io.github.kizio806.spectraevents.application.config.spec.EventParameterType;
import io.github.kizio806.spectraevents.platform.bukkit.config.BukkitEventSettingsStore;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;

/** Renders operator-editable runtime overrides for one event definition. */
public final class EventConfigurationDetailScreen {
  static final int SLOT_BACK = 49;
  static final int SLOT_REFRESH = 53;

  private EventConfigurationDetailScreen() {}

  public static Inventory createInventory(
      String definitionId,
      EventDefinitionRegistry definitions,
      BukkitEventSettingsStore settingsStore,
      LocaleCatalog locales) {
    var definition = definitions.findById(definitionId).orElseThrow();
    Map<String, Object> settings = settingsStore.overridesFor(definitionId);
    Map<Integer, String> payloads = new LinkedHashMap<>();
    int slot = 10;
    for (var declaration : definition.sourceSpec().parameters().values()) {
      if (!declaration.guiEditable()) {
        continue;
      }
      if (slot >= 36) {
        break;
      }
      payloads.put(slot++, declaration.name());
    }
    Inventory inventory =
        AdminGuiHolder.createInventory(
            AdminGuiController.MenuType.EVENT_CONFIGURATION_DETAIL,
            definitionId,
            payloads,
            54,
            Component.text(
                locales.message("admin.configuration.configure", Map.of("event", definitionId)),
                NamedTextColor.YELLOW));

    for (Map.Entry<Integer, String> entry : payloads.entrySet()) {
      String parameter = entry.getValue();
      var declaration = definition.sourceSpec().parameters().get(parameter);
      Object value = settings.getOrDefault(parameter, declaration.defaultValue());
      String displayedValue =
          declaration.type() == EventParameterType.DURATION
              ? DurationText.format(DurationText.parse(value))
              : String.valueOf(value);
      String range;
      if (declaration.type() == EventParameterType.DURATION) {
        String minText =
            declaration.minimum() != null
                ? DurationText.format(Duration.ofSeconds(declaration.minimum().longValue()))
                : "unbounded";
        String maxText =
            declaration.maximum() != null
                ? DurationText.format(Duration.ofSeconds(declaration.maximum().longValue()))
                : "unbounded";
        range =
            minText
                + ".."
                + maxText
                + " step "
                + DurationText.format(Duration.ofSeconds(declaration.step().longValue()));
      } else {
        String minText =
            declaration.minimum() != null ? declaration.minimum().toString() : "unbounded";
        String maxText =
            declaration.maximum() != null ? declaration.maximum().toString() : "unbounded";
        range = minText + ".." + maxText + " step " + declaration.step();
      }
      inventory.setItem(
          entry.getKey(),
          MainScreen.createGuiItem(
              Material.COMPARATOR,
              Component.text(parameter, NamedTextColor.GOLD),
              List.of(
                  Component.text(
                      locales.message(
                          "admin.configuration.current", Map.of("value", displayedValue)),
                      NamedTextColor.YELLOW),
                  Component.text(
                      locales.message("admin.configuration.range", Map.of("range", range)),
                      NamedTextColor.GRAY),
                  Component.text(
                      locales.message("admin.configuration.increase"), NamedTextColor.GREEN),
                  Component.text(
                      locales.message("admin.configuration.decrease"), NamedTextColor.RED),
                  Component.text(
                      locales.message("admin.configuration.exact-command"),
                      NamedTextColor.DARK_GRAY))));
    }
    inventory.setItem(
        SLOT_BACK,
        MainScreen.createGuiItem(
            Material.BARRIER,
            Component.text(locales.message("admin.configuration.back"), NamedTextColor.RED),
            List.of()));
    inventory.setItem(
        SLOT_REFRESH,
        MainScreen.createGuiItem(
            Material.CLOCK,
            Component.text(locales.message("common.refresh"), NamedTextColor.AQUA),
            List.of(
                Component.text(
                    locales.message("admin.configuration.refresh"), NamedTextColor.GRAY))));
    return inventory;
  }
}
