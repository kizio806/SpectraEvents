package io.github.kizio806.spectraevents.platform.paper.interaction;

import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.application.execution.EventExecutionEngine;
import io.github.kizio806.spectraevents.application.execution.ExecutionContext;
import io.github.kizio806.spectraevents.application.model.runtime.ResourceRole;
import io.github.kizio806.spectraevents.application.service.EventOrchestrationService;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstance;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstanceId;
import io.github.kizio806.spectraevents.platform.bukkit.metadata.BukkitPdcKeys;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Generic interaction router that listens to native Bukkit entity interactions, extracts PDC data,
 * resolves the core domain event instance, and delegates to a specific handler.
 */
public final class PaperInteractionRouter implements Listener {
  private final EventOrchestrationService orchestrationService;
  private final EventExecutionEngine executionEngine;
  private final LocaleCatalog locales;
  private final Map<String, EventInteractionDelegate> delegates = new ConcurrentHashMap<>();

  public PaperInteractionRouter(
      EventOrchestrationService orchestrationService,
      EventExecutionEngine executionEngine,
      LocaleCatalog locales) {
    this.orchestrationService = orchestrationService;
    this.executionEngine = executionEngine;
    this.locales = locales;
  }

  /** Registers a delegate for a specific event definition ID (e.g., "meteor"). */
  public void registerDelegate(String definitionId, EventInteractionDelegate delegate) {
    delegates.put(definitionId, delegate);
  }

  @EventHandler(ignoreCancelled = true)
  public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
    if (handleEntityEvent(event.getPlayer(), event.getRightClicked())) {
      event.setCancelled(true);
    }
  }

  @EventHandler(ignoreCancelled = true)
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    if (event.getDamager() instanceof Player player) {
      if (handleCombatDamage(player, event.getEntity(), event.getFinalDamage())) {
        event.setCancelled(true);
      }
    }
  }

  private boolean handleCombatDamage(Player player, Entity target, double finalDamage) {
    boolean hitbox = isInteractionHitbox(target);
    if (executionEngine == null) {
      return hitbox && handleEntityEvent(player, target);
    }
    PersistentDataContainer pdc = target.getPersistentDataContainer();
    String instanceIdStr = pdc.get(BukkitPdcKeys.EVENT_INSTANCE_ID, PersistentDataType.STRING);
    if (instanceIdStr == null) {
      return false;
    }
    try {
      EventInstanceId instanceId = new EventInstanceId(UUID.fromString(instanceIdStr));
      orchestrationService.getEventInfo(instanceId.toString());
      executionEngine.recordExternalContribution(instanceId, player.getUniqueId(), finalDamage);
      executionEngine.evaluateTrigger(
          instanceId,
          new io.github.kizio806.spectraevents.core.event.execution.trigger.CoreTriggers
              .CombatDamageTrigger(),
          ExecutionContext.withCombatDamage(player, player.getUniqueId(), finalDamage));
      if (hitbox) {
        handleEntityEvent(player, target);
        return true;
      }
      return false;
    } catch (IllegalArgumentException ignored) {
      return hitbox;
    }
  }

  private static boolean isInteractionHitbox(Entity entity) {
    String role =
        entity
            .getPersistentDataContainer()
            .get(BukkitPdcKeys.RESOURCE_ROLE, PersistentDataType.STRING);
    return ResourceRole.INTERACTION_HITBOX.name().equals(role);
  }

  private boolean handleEntityEvent(Player player, Entity clicked) {
    PersistentDataContainer pdc = clicked.getPersistentDataContainer();
    String instanceIdStr = pdc.get(BukkitPdcKeys.EVENT_INSTANCE_ID, PersistentDataType.STRING);
    if (instanceIdStr == null) {
      return false;
    }

    try {
      EventInstanceId instanceId = new EventInstanceId(UUID.fromString(instanceIdStr));
      EventInstance instance = orchestrationService.getEventInfo(instanceId.toString());

      String modelIdStr = pdc.get(BukkitPdcKeys.MODEL_DEFINITION_ID, PersistentDataType.STRING);
      String phase = instance.currentPhase().map(p -> p.value()).orElse("none");

      EventInteractionDelegate delegate = delegates.get(instance.definitionId().value());
      if (delegate != null) {
        delegate.handleInteraction(player, instance, phase, modelIdStr);
      } else if (executionEngine != null) {
        boolean handled =
            executionEngine.evaluateTrigger(
                instanceId,
                new io.github.kizio806.spectraevents.application.config.compiled
                    .ConfiguredTriggerDefinition("interaction"),
                ExecutionContext.withActor(player, player.getUniqueId()));
        if (handled) {
          executionEngine
              .stateStore()
              .get(instanceId)
              .ifPresent(
                  state -> {
                    if (state.isLocked()) {
                      long remaining = state.lockedUntilMillis() - System.currentTimeMillis();
                      String seconds =
                          String.format(java.util.Locale.ROOT, "%.1f", remaining / 1000.0f);
                      String message =
                          locales.message(
                              "messages.interaction-locked", Map.of("seconds", seconds));
                      player.sendMessage(Component.text(message, NamedTextColor.RED));
                    }
                  });
        }
      }
      return true;

    } catch (IllegalArgumentException e) {
      player.sendMessage(
          Component.text(
              locales.message("messages.interaction-invalid-instance", Map.of("id", instanceIdStr)),
              NamedTextColor.RED));
      return true;
    }
  }
}
