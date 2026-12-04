package io.github.kizio806.spectraevents.platform.spigot.interaction;

import io.github.kizio806.spectraevents.application.config.compiled.ConfiguredTriggerDefinition;
import io.github.kizio806.spectraevents.application.execution.EventExecutionEngine;
import io.github.kizio806.spectraevents.application.execution.ExecutionContext;
import io.github.kizio806.spectraevents.application.model.runtime.ResourceRole;
import io.github.kizio806.spectraevents.application.service.EventOrchestrationService;
import io.github.kizio806.spectraevents.core.event.execution.trigger.CoreTriggers.CombatDamageTrigger;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstanceId;
import io.github.kizio806.spectraevents.platform.bukkit.metadata.BukkitPdcKeys;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;

/** Routes Bukkit entity events into the shared event engine. */
public final class SpigotEventRouter implements Listener {
  private final EventOrchestrationService orchestrationService;
  private final EventExecutionEngine executionEngine;

  public SpigotEventRouter(
      EventOrchestrationService orchestrationService, EventExecutionEngine executionEngine) {
    this.orchestrationService = orchestrationService;
    this.executionEngine = executionEngine;
  }

  @EventHandler(ignoreCancelled = true)
  public void onInteract(PlayerInteractEntityEvent event) {
    if (handleInteraction(event.getPlayer(), event.getRightClicked())) {
      event.setCancelled(true);
    }
  }

  @EventHandler(ignoreCancelled = true)
  public void onDamage(EntityDamageByEntityEvent event) {
    if (event.getDamager() instanceof Player player
        && handleCombatDamage(player, event.getEntity(), event.getFinalDamage())) {
      event.setCancelled(true);
    }
  }

  private boolean handleCombatDamage(Player player, Entity entity, double finalDamage) {
    EventInstanceId instanceId = instanceId(entity);
    if (instanceId == null) {
      return false;
    }
    boolean hitbox = isInteractionHitbox(entity);
    try {
      orchestrationService.getEventInfo(instanceId.toString());
      executionEngine.recordExternalContribution(instanceId, player.getUniqueId(), finalDamage);
      executionEngine.evaluateTrigger(
          instanceId,
          new CombatDamageTrigger(),
          ExecutionContext.withCombatDamage(player, player.getUniqueId(), finalDamage));
      if (hitbox) {
        handleInteraction(player, entity);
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

  @EventHandler(ignoreCancelled = true)
  public void onDeath(EntityDeathEvent event) {
    EventInstanceId instanceId = instanceId(event.getEntity());
    if (instanceId == null) {
      return;
    }
    try {
      orchestrationService.getEventInfo(instanceId.toString());
      Player killer = event.getEntity().getKiller();
      ExecutionContext context =
          killer == null
              ? ExecutionContext.EMPTY
              : new ExecutionContext(killer, killer.getUniqueId(), Map.of());
      String waveId =
          event
              .getEntity()
              .getPersistentDataContainer()
              .get(BukkitPdcKeys.WAVE_ID, PersistentDataType.STRING);
      if (waveId != null) {
        executionEngine.recordWaveEntityDeath(
            instanceId, waveId, event.getEntity().getUniqueId(), context);
      }
      executionEngine.evaluateTrigger(
          instanceId, new ConfiguredTriggerDefinition("entity_death"), context);
    } catch (IllegalArgumentException ignored) {
      // Stale platform entity is removed by reconciliation/cleanup.
    }
  }

  private boolean handleInteraction(Player player, Entity entity) {
    EventInstanceId instanceId = instanceId(entity);
    if (instanceId == null) {
      return false;
    }
    try {
      orchestrationService.getEventInfo(instanceId.toString());
      executionEngine.evaluateTrigger(
          instanceId,
          new ConfiguredTriggerDefinition("interaction"),
          ExecutionContext.withActor(player, player.getUniqueId()));
      return true;
    } catch (IllegalArgumentException ignored) {
      return true;
    }
  }

  private EventInstanceId instanceId(Entity entity) {
    String raw =
        entity
            .getPersistentDataContainer()
            .get(BukkitPdcKeys.EVENT_INSTANCE_ID, PersistentDataType.STRING);
    if (raw == null) {
      return null;
    }
    try {
      return new EventInstanceId(UUID.fromString(raw));
    } catch (IllegalArgumentException ignored) {
      return null;
    }
  }
}
