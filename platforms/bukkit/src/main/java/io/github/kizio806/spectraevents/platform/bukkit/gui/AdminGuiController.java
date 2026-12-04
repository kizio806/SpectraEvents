package io.github.kizio806.spectraevents.platform.bukkit.gui;

import io.github.kizio806.spectraevents.application.config.DurationText;
import io.github.kizio806.spectraevents.application.config.compiler.EventDefinitionCompiler;
import io.github.kizio806.spectraevents.application.config.compiler.EventDefinitionCompilerException;
import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.application.config.registry.EventDefinitionRegistry;
import io.github.kizio806.spectraevents.application.config.spec.EventParameterSpec;
import io.github.kizio806.spectraevents.application.config.spec.EventParameterType;
import io.github.kizio806.spectraevents.application.execution.EventLocation;
import io.github.kizio806.spectraevents.application.execution.EventRuntimeStateStore;
import io.github.kizio806.spectraevents.application.integration.IntegrationRegistry;
import io.github.kizio806.spectraevents.application.port.EventInstanceRepository;
import io.github.kizio806.spectraevents.application.service.EventOrchestrationService;
import io.github.kizio806.spectraevents.application.update.UpdateService;
import io.github.kizio806.spectraevents.core.event.definition.EventDefinitionId;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstance;
import io.github.kizio806.spectraevents.platform.bukkit.config.BukkitEventSettingsStore;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

/** Controls opening screens and handles click events for the SpectraEvents Admin GUI. */
public final class AdminGuiController implements Listener {
  public enum MenuType {
    MAIN,
    DASHBOARD,
    ACTIVE_EVENTS,
    DEFINITIONS,
    /** Detail view for a single event definition — shows phases and offers a Start button. */
    DEFINITION_DETAIL,
    EVENT_INSTANCE_DETAIL,
    EVENT_CANCEL_CONFIRMATION,
    EVENT_CONFIGURATION,
    EVENT_CONFIGURATION_DETAIL,
    LOCATIONS,
    LOCATION_REMOVE_CONFIRMATION,
    INTEGRATIONS,
    UPDATES
  }

  private final EventDefinitionRegistry definitionRegistry;
  private final EventInstanceRepository instanceRepository;
  private final EventRuntimeStateStore stateStore;
  private final IntegrationRegistry integrationRegistry;
  private final UpdateService updateService;
  private final EventOrchestrationService orchestrationService;
  private final BukkitEventSettingsStore settingsStore;
  private final LocaleCatalog locales;

  private final Map<UUID, MenuType> openSessions = new ConcurrentHashMap<>();

  public AdminGuiController(
      EventDefinitionRegistry definitionRegistry,
      EventInstanceRepository instanceRepository,
      IntegrationRegistry integrationRegistry,
      UpdateService updateService,
      EventOrchestrationService orchestrationService,
      BukkitEventSettingsStore settingsStore,
      LocaleCatalog locales) {
    this(
        definitionRegistry,
        instanceRepository,
        null,
        integrationRegistry,
        updateService,
        orchestrationService,
        settingsStore,
        locales);
  }

  public AdminGuiController(
      EventDefinitionRegistry definitionRegistry,
      EventInstanceRepository instanceRepository,
      EventRuntimeStateStore stateStore,
      IntegrationRegistry integrationRegistry,
      UpdateService updateService,
      EventOrchestrationService orchestrationService,
      BukkitEventSettingsStore settingsStore,
      LocaleCatalog locales) {
    this.definitionRegistry = Objects.requireNonNull(definitionRegistry, "definitionRegistry");
    this.instanceRepository = Objects.requireNonNull(instanceRepository, "instanceRepository");
    this.stateStore = stateStore;
    this.integrationRegistry = Objects.requireNonNull(integrationRegistry, "integrationRegistry");
    this.updateService = Objects.requireNonNull(updateService, "updateService");
    this.orchestrationService =
        Objects.requireNonNull(orchestrationService, "orchestrationService");
    this.settingsStore = Objects.requireNonNull(settingsStore, "settingsStore");
    this.locales = Objects.requireNonNull(locales, "locales");
  }

  public Optional<MenuType> getOpenSession(UUID playerId) {
    return Optional.ofNullable(openSessions.get(playerId));
  }

  public boolean hasOpenSession(UUID playerId) {
    return openSessions.containsKey(playerId);
  }

  public void openMainMenu(Player player) {
    openSessions.put(player.getUniqueId(), MenuType.MAIN);
    player.openInventory(MainScreen.createInventory(locales));
  }

  private void openDashboard(Player player) {
    openSessions.put(player.getUniqueId(), MenuType.DASHBOARD);
    player.openInventory(
        stateStore != null
            ? DashboardScreen.createInventory(
                definitionRegistry, stateStore, integrationRegistry, locales)
            : DashboardScreen.createInventory(
                definitionRegistry, instanceRepository, integrationRegistry, locales));
  }

  public void openActiveEventsMenu(Player player) {
    openActiveEventsMenu(player, 0);
  }

  private void openActiveEventsMenu(Player player, int page) {
    openSessions.put(player.getUniqueId(), MenuType.ACTIVE_EVENTS);
    player.openInventory(ActiveEventsScreen.createInventory(instanceRepository, locales, page));
  }

  public void openDefinitionsMenu(Player player) {
    openDefinitionsMenu(player, 0);
  }

  private void openDefinitionsMenu(Player player, int page) {
    openSessions.put(player.getUniqueId(), MenuType.DEFINITIONS);
    player.openInventory(DefinitionsScreen.createInventory(definitionRegistry, locales, page));
  }

  public void openEventInstanceDetailMenu(Player player, String instanceId) {
    try {
      EventInstance instance = orchestrationService.getEventInfo(instanceId);
      openSessions.put(player.getUniqueId(), MenuType.EVENT_INSTANCE_DETAIL);
      player.openInventory(
          EventInstanceDetailScreen.createInventory(
              instance,
              Objects.requireNonNull(orchestrationService.executionEngine(), "executionEngine"),
              locales));
    } catch (IllegalArgumentException exception) {
      GuiText.send(
          player,
          GuiText.component(locales, "admin.messages.instance-missing", NamedTextColor.RED));
      openActiveEventsMenu(player);
    }
  }

  private void openEventCancellationConfirmation(Player player, String instanceId) {
    openSessions.put(player.getUniqueId(), MenuType.EVENT_CANCEL_CONFIRMATION);
    player.openInventory(EventCancelConfirmationScreen.createInventory(instanceId, locales));
  }

  public void openConfigurationMenu(Player player) {
    openConfigurationMenu(player, 0);
  }

  private void openConfigurationMenu(Player player, int page) {
    openSessions.put(player.getUniqueId(), MenuType.EVENT_CONFIGURATION);
    player.openInventory(
        EventConfigurationScreen.createInventory(definitionRegistry, settingsStore, locales, page));
  }

  private void openConfigurationDetailMenu(Player player, String definitionId) {
    openSessions.put(player.getUniqueId(), MenuType.EVENT_CONFIGURATION_DETAIL);
    player.openInventory(
        EventConfigurationDetailScreen.createInventory(
            definitionId, definitionRegistry, settingsStore, locales));
  }

  public void openLocationsMenu(Player player) {
    openLocationsMenu(player, 0);
  }

  private void openLocationsMenu(Player player, int page) {
    openSessions.put(player.getUniqueId(), MenuType.LOCATIONS);
    player.openInventory(LocationsScreen.createInventory(settingsStore, locales, page));
  }

  /**
   * Opens the definition detail screen for the given definition ID.
   *
   * @param player the player opening the screen
   * @param definitionId the definition to display
   */
  public void openDefinitionDetailMenu(Player player, String definitionId) {
    var inv = DefinitionDetailScreen.createInventory(definitionId, definitionRegistry, locales);
    if (inv == null) {
      GuiText.send(
          player,
          GuiText.component(
              locales,
              "admin.messages.definition-missing",
              NamedTextColor.RED,
              Map.of("definition", definitionId)));
      return;
    }
    openSessions.put(player.getUniqueId(), MenuType.DEFINITION_DETAIL);
    player.openInventory(inv);
  }

  public void openIntegrationsMenu(Player player) {
    openSessions.put(player.getUniqueId(), MenuType.INTEGRATIONS);
    player.openInventory(IntegrationsScreen.createInventory(integrationRegistry, locales));
  }

  public void openUpdatesMenu(Player player) {
    openSessions.put(player.getUniqueId(), MenuType.UPDATES);
    player.openInventory(UpdatesScreen.createInventory(updateService, locales));
  }

  @EventHandler
  public void onInventoryClick(InventoryClickEvent event) {
    if (!(event.getInventory().getHolder() instanceof AdminGuiHolder holder)) return;

    event.setCancelled(true);

    if (!(event.getWhoClicked() instanceof Player player)) return;

    int slot = event.getRawSlot();
    switch (holder.menuType()) {
      case MAIN -> {
        if (slot == 4) openDashboard(player);
        else if (slot == 10) openActiveEventsMenu(player);
        else if (slot == 12) openDefinitionsMenu(player);
        else if (slot == 14) openIntegrationsMenu(player);
        else if (slot == 16) openUpdatesMenu(player);
        else if (slot == 20) openConfigurationMenu(player);
        else if (slot == 22) openLocationsMenu(player);
      }
      case DASHBOARD -> {
        if (slot == 22) {
          openDashboard(player);
        } else if (slot == 26) {
          openMainMenu(player);
        }
      }
      case ACTIVE_EVENTS -> {
        if (slot == 49) {
          openMainMenu(player);
        } else if (slot == EventGuiPagination.SLOT_PREVIOUS) {
          openActiveEventsMenu(player, currentPage(holder) - 1);
        } else if (slot == EventGuiPagination.SLOT_NEXT) {
          openActiveEventsMenu(player, currentPage(holder) + 1);
        } else if (slot == 53) {
          openActiveEventsMenu(player, currentPage(holder));
        } else {
          String instanceId = holder.payloadForSlot(slot);
          if (instanceId != null) {
            openEventInstanceDetailMenu(player, instanceId);
          }
        }
      }
      case DEFINITIONS -> {
        if (slot == 49) {
          openMainMenu(player);
        } else if (slot == EventGuiPagination.SLOT_PREVIOUS) {
          openDefinitionsMenu(player, currentPage(holder) - 1);
        } else if (slot == EventGuiPagination.SLOT_NEXT) {
          openDefinitionsMenu(player, currentPage(holder) + 1);
        } else if (slot == 53) {
          openDefinitionsMenu(player, currentPage(holder));
        } else {
          String definitionId = holder.payloadForSlot(slot);
          if (definitionId != null) {
            openDefinitionDetailMenu(player, definitionId);
          }
        }
      }
      case DEFINITION_DETAIL -> {
        if (slot == DefinitionDetailScreen.SLOT_BACK) {
          openDefinitionsMenu(player);
        } else if (slot == DefinitionDetailScreen.SLOT_START) {
          startEventFromGui(player, holder.extra());
        }
      }
      case EVENT_INSTANCE_DETAIL -> {
        if (slot == EventInstanceDetailScreen.SLOT_BACK) {
          openActiveEventsMenu(player);
        } else if (slot == EventInstanceDetailScreen.SLOT_CANCEL) {
          openEventCancellationConfirmation(player, holder.extra());
        } else if (slot == EventInstanceDetailScreen.SLOT_REFRESH) {
          openEventInstanceDetailMenu(player, holder.extra());
        }
      }
      case EVENT_CANCEL_CONFIRMATION -> {
        if (slot == EventCancelConfirmationScreen.SLOT_CONFIRM) {
          cancelEventFromGui(player, holder.extra());
        } else if (slot == EventCancelConfirmationScreen.SLOT_ABORT) {
          openEventInstanceDetailMenu(player, holder.extra());
        }
      }
      case EVENT_CONFIGURATION -> {
        if (slot == 49) {
          openMainMenu(player);
        } else if (slot == EventGuiPagination.SLOT_PREVIOUS) {
          openConfigurationMenu(player, currentPage(holder) - 1);
        } else if (slot == EventGuiPagination.SLOT_NEXT) {
          openConfigurationMenu(player, currentPage(holder) + 1);
        } else if (slot == 53) {
          openConfigurationMenu(player, currentPage(holder));
        } else {
          String definitionId = holder.payloadForSlot(slot);
          if (definitionId != null) {
            openConfigurationDetailMenu(player, definitionId);
          }
        }
      }
      case EVENT_CONFIGURATION_DETAIL -> {
        if (slot == EventConfigurationDetailScreen.SLOT_BACK) {
          openConfigurationMenu(player);
        } else if (slot == EventConfigurationDetailScreen.SLOT_REFRESH) {
          openConfigurationDetailMenu(player, holder.extra());
        } else {
          String parameter = holder.payloadForSlot(slot);
          if (parameter != null) {
            adjustConfiguration(player, holder.extra(), parameter, event.isRightClick());
          }
        }
      }
      case LOCATIONS -> {
        if (slot == 49) {
          openMainMenu(player);
        } else if (slot == 45) {
          saveCurrentLocation(player);
        } else if (slot == EventGuiPagination.SLOT_PREVIOUS) {
          openLocationsMenu(player, currentPage(holder) - 1);
        } else if (slot == EventGuiPagination.SLOT_NEXT) {
          openLocationsMenu(player, currentPage(holder) + 1);
        } else if (slot == 53) {
          openLocationsMenu(player, currentPage(holder));
        } else {
          String locationName = holder.payloadForSlot(slot);
          if (locationName != null) {
            openLocationRemovalConfirmation(player, locationName);
          }
        }
      }
      case LOCATION_REMOVE_CONFIRMATION -> {
        if (slot == LocationRemoveConfirmationScreen.SLOT_CONFIRM) {
          removeLocationFromGui(player, holder.extra());
        } else if (slot == LocationRemoveConfirmationScreen.SLOT_ABORT) {
          openLocationsMenu(player);
        }
      }
      case INTEGRATIONS -> {
        if (slot == 31) openMainMenu(player);
      }
      case UPDATES -> {
        if (slot == 22) openMainMenu(player);
      }
      default -> {}
    }
  }

  @EventHandler
  public void onInventoryClose(InventoryCloseEvent event) {
    openSessions.remove(event.getPlayer().getUniqueId());
  }

  private void startEventFromGui(Player player, String definitionId) {
    if (definitionId == null || definitionId.isBlank()) {
      GuiText.send(
          player,
          GuiText.component(locales, "admin.messages.no-definition-selected", NamedTextColor.RED));
      return;
    }
    try {
      var loc = player.getLocation();
      String worldName = player.getWorld().getName();
      EventLocation platformLocation =
          new EventLocation(
              worldName, loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
      var registered =
          definitionRegistry
              .get(new EventDefinitionId(definitionId))
              .orElseThrow(() -> new IllegalArgumentException("Definition is not registered."));
      var engine =
          Objects.requireNonNull(orchestrationService.executionEngine(), "executionEngine");
      var instance =
          engine.startEvent(
              new EventDefinitionCompiler()
                  .compile(registered.sourceSpec(), settingsStore.overridesFor(definitionId)),
              platformLocation);
      GuiText.send(
          player,
          Component.text(
              "Started " + definitionId + " (" + instance.id() + ")", NamedTextColor.GREEN));
      player.closeInventory();
    } catch (Exception e) {
      GuiText.send(
          player,
          GuiText.component(
              locales,
              "admin.messages.start-failed",
              NamedTextColor.RED,
              Map.of("reason", e.getMessage() != null ? e.getMessage() : "unknown")));
    }
  }

  private void adjustConfiguration(
      Player player, String definitionId, String parameter, boolean decrease) {
    try {
      var declaration =
          definitionRegistry
              .findById(definitionId)
              .orElseThrow()
              .sourceSpec()
              .parameters()
              .get(parameter);
      Object value =
          settingsStore
              .overridesFor(definitionId)
              .getOrDefault(parameter, declaration.defaultValue());
      String adjusted = adjustedValue(declaration, value, decrease);
      new EventDefinitionCompiler()
          .compile(
              definitionRegistry.findById(definitionId).orElseThrow().sourceSpec(),
              Map.of(parameter, adjusted));
      settingsStore.setParameter(definitionId, parameter, adjusted);
      GuiText.send(
          player,
          Component.text(
              locales.message(
                  "admin.configuration.saved",
                  Map.of("parameter", parameter, "event", definitionId, "value", adjusted)),
              NamedTextColor.GREEN));
      openConfigurationDetailMenu(player, definitionId);
    } catch (EventDefinitionCompilerException
        | IllegalArgumentException
        | IllegalStateException exception) {
      GuiText.send(
          player,
          GuiText.component(
              locales,
              "admin.messages.setting-not-saved",
              NamedTextColor.RED,
              Map.of("reason", exception.getMessage())));
    }
  }

  private String adjustedValue(EventParameterSpec declaration, Object value, boolean decrease) {
    if (declaration.type() == EventParameterType.DURATION) {
      long milliseconds = DurationText.parse(value).toMillis();
      long adjusted =
          Math.max(
              1L,
              milliseconds
                  + (decrease
                      ? -declaration.step().longValue() * 1_000L
                      : declaration.step().longValue() * 1_000L));
      return DurationText.format(Duration.ofMillis(adjusted));
    }
    BigDecimal adjusted =
        new BigDecimal(String.valueOf(value))
            .add(decrease ? declaration.step().negate() : declaration.step());
    if (declaration.minimum() != null) {
      adjusted = adjusted.max(declaration.minimum());
    }
    if (declaration.maximum() != null) {
      adjusted = adjusted.min(declaration.maximum());
    }
    if (declaration.type() == EventParameterType.INTEGER) {
      return adjusted.toBigIntegerExact().toString();
    }
    return adjusted.stripTrailingZeros().toPlainString();
  }

  private void cancelEventFromGui(Player player, String instanceId) {
    try {
      orchestrationService.cancelEvent(Objects.requireNonNull(instanceId, "instanceId"));
      GuiText.send(
          player,
          GuiText.component(locales, "admin.messages.event-cancelled", NamedTextColor.GREEN));
      openActiveEventsMenu(player);
    } catch (EventDefinitionCompilerException
        | IllegalArgumentException
        | IllegalStateException exception) {
      GuiText.send(
          player,
          GuiText.component(
              locales,
              "admin.messages.cancel-failed",
              NamedTextColor.RED,
              Map.of("reason", exception.getMessage())));
      openActiveEventsMenu(player);
    }
  }

  private void saveCurrentLocation(Player player) {
    String name = "location_" + (settingsStore.locations().size() + 1);
    var location = player.getLocation();
    String worldName = player.getWorld().getName();
    settingsStore.saveLocation(
        name,
        new EventLocation(
            worldName,
            location.getX(),
            location.getY(),
            location.getZ(),
            location.getYaw(),
            location.getPitch()));
    GuiText.send(
        player,
        GuiText.component(
            locales,
            "admin.messages.location-saved",
            NamedTextColor.GREEN,
            Map.of("location", name)));
    openLocationsMenu(player);
  }

  private void openLocationRemovalConfirmation(Player player, String locationName) {
    openSessions.put(player.getUniqueId(), MenuType.LOCATION_REMOVE_CONFIRMATION);
    player.openInventory(LocationRemoveConfirmationScreen.createInventory(locationName, locales));
  }

  private void removeLocationFromGui(Player player, String locationName) {
    if (locationName == null || !settingsStore.removeLocation(locationName)) {
      GuiText.send(
          player,
          GuiText.component(locales, "admin.messages.location-missing", NamedTextColor.RED));
    } else {
      GuiText.send(
          player,
          GuiText.component(locales, "admin.messages.location-removed", NamedTextColor.GREEN));
    }
    openLocationsMenu(player);
  }

  private int currentPage(AdminGuiHolder holder) {
    try {
      return Math.max(0, Integer.parseInt(Objects.requireNonNullElse(holder.extra(), "0")));
    } catch (NumberFormatException ignored) {
      return 0;
    }
  }
}
