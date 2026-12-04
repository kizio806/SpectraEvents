package io.github.kizio806.spectraevents.platform.bukkit.loot;

import io.github.kizio806.spectraevents.application.execution.EventExecutionEngine;
import io.github.kizio806.spectraevents.application.execution.EventRuntimeState;
import io.github.kizio806.spectraevents.application.execution.ExecutionContext;
import io.github.kizio806.spectraevents.application.port.EventInstanceRepository;
import io.github.kizio806.spectraevents.core.event.execution.action.CoreActions;
import io.github.kizio806.spectraevents.core.event.execution.trigger.CoreTriggers;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstanceId;
import io.github.kizio806.spectraevents.platform.bukkit.concurrent.AsyncFutures;
import io.github.kizio806.spectraevents.platform.bukkit.integration.item.CustomItemProvider;
import io.github.kizio806.spectraevents.platform.bukkit.metadata.BukkitPdcKeys;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Shared Bukkit event listener handling atomic player interactions with shared loot containers and
 * ground loot items.
 */
public final class BukkitSharedLootListener implements Listener {
  private final Plugin plugin;
  private final EventInstanceRepository repository;
  private final EventExecutionEngine engine;
  private final BiConsumer<Player, Runnable> playerTaskRunner;
  private final BiConsumer<Entity, Runnable> entityTaskRunner;
  private final List<CustomItemProvider> itemProviders;

  public BukkitSharedLootListener(
      Plugin plugin,
      EventInstanceRepository repository,
      EventExecutionEngine engine,
      BiConsumer<Player, Runnable> playerTaskRunner) {
    this(plugin, repository, engine, playerTaskRunner, (entity, task) -> task.run(), List.of());
  }

  public BukkitSharedLootListener(
      Plugin plugin,
      EventInstanceRepository repository,
      EventExecutionEngine engine,
      BiConsumer<Player, Runnable> playerTaskRunner,
      BiConsumer<Entity, Runnable> entityTaskRunner) {
    this(plugin, repository, engine, playerTaskRunner, entityTaskRunner, List.of());
  }

  public BukkitSharedLootListener(
      Plugin plugin,
      EventInstanceRepository repository,
      EventExecutionEngine engine,
      BiConsumer<Player, Runnable> playerTaskRunner,
      BiConsumer<Entity, Runnable> entityTaskRunner,
      List<CustomItemProvider> itemProviders) {
    this.plugin = Objects.requireNonNull(plugin, "plugin");
    this.repository = Objects.requireNonNull(repository, "repository");
    this.engine = Objects.requireNonNull(engine, "engine");
    this.playerTaskRunner = Objects.requireNonNull(playerTaskRunner, "playerTaskRunner");
    this.entityTaskRunner = Objects.requireNonNull(entityTaskRunner, "entityTaskRunner");
    this.itemProviders = List.copyOf(Objects.requireNonNull(itemProviders, "itemProviders"));
  }

  @EventHandler(ignoreCancelled = true)
  public void onClick(InventoryClickEvent event) {
    if (!(event.getInventory().getHolder() instanceof BukkitSharedLootHolder holder)) {
      return;
    }
    event.setCancelled(true);
    if (!(event.getWhoClicked() instanceof Player player)
        || event.getRawSlot() < 0
        || event.getRawSlot() >= event.getInventory().getSize()) {
      return;
    }
    var state = engine.stateStore().get(holder.instanceId()).orElse(null);
    if (state == null) {
      return;
    }
    var taken = state.takeSharedLootSlot(event.getRawSlot());
    if (taken.isEmpty()) {
      return;
    }
    var stack = taken.orElseThrow();
    AsyncFutures.discard(
        repository
            .saveStateDurablyAsync(state)
            .whenComplete(
                (ignored, failure) ->
                    playerTaskRunner.accept(
                        player,
                        () -> {
                          if (failure != null || !player.isOnline()) {
                            state.restoreSharedLootSlot(event.getRawSlot(), stack);
                            fail(holder.instanceId(), failure);
                            return;
                          }
                          giveOrDropOverflow(player, item(stack));
                          event.getInventory().setItem(event.getRawSlot(), null);
                          ExecutionContext context =
                              ExecutionContext.withActor(player, player.getUniqueId());
                          engine.evaluateTrigger(
                              holder.instanceId(),
                              new CoreTriggers.LootItemTakenTrigger(),
                              context);
                          if (state.sharedLootEmpty()) {
                            engine.evaluateTrigger(
                                holder.instanceId(),
                                new CoreTriggers.LootContainerEmptiedTrigger(),
                                context);
                          }
                        })));
  }

  @EventHandler(ignoreCancelled = true)
  public void onGroundLootPickup(EntityPickupItemEvent event) {
    Item item = event.getItem();
    String rawId =
        item.getPersistentDataContainer()
            .get(BukkitPdcKeys.EVENT_INSTANCE_ID, PersistentDataType.STRING);
    Integer slot =
        item.getPersistentDataContainer()
            .get(BukkitPdcKeys.GROUND_LOOT_SLOT, PersistentDataType.INTEGER);
    if (rawId == null || slot == null) {
      return;
    }
    if (!(event.getEntity() instanceof Player)) {
      event.setCancelled(true);
      return;
    }
    event.setCancelled(true);
    consumeGroundLoot(rawId, slot, (Player) event.getEntity(), item);
  }

  @EventHandler(ignoreCancelled = true)
  public void onGroundLootDespawn(ItemDespawnEvent event) {
    Item item = event.getEntity();
    String rawId =
        item.getPersistentDataContainer()
            .get(BukkitPdcKeys.EVENT_INSTANCE_ID, PersistentDataType.STRING);
    Integer slot =
        item.getPersistentDataContainer()
            .get(BukkitPdcKeys.GROUND_LOOT_SLOT, PersistentDataType.INTEGER);
    if (rawId != null && slot != null) {
      consumeGroundLoot(rawId, slot, null, item);
    }
  }

  private void consumeGroundLoot(String rawId, int slot, Player player, Item groundItem) {
    try {
      EventInstanceId instanceId = new EventInstanceId(UUID.fromString(rawId));
      EventRuntimeState cached = engine.stateStore().get(instanceId).orElse(null);
      if (cached != null) {
        consumeGroundLootWithState(instanceId, cached, slot, player, groundItem);
        return;
      }
      AsyncFutures.discard(
          CompletableFuture.supplyAsync(() -> repository.findState(instanceId).orElse(null))
              .whenComplete(
                  (loaded, failure) -> {
                    if (failure != null) {
                      fail(instanceId, failure);
                      return;
                    }
                    if (loaded == null) {
                      return;
                    }
                    engine.stateStore().put(loaded);
                    if (player != null) {
                      playerTaskRunner.accept(
                          player,
                          () ->
                              consumeGroundLootWithState(
                                  instanceId, loaded, slot, player, groundItem));
                    } else {
                      entityTaskRunner.accept(
                          groundItem,
                          () ->
                              consumeGroundLootWithState(
                                  instanceId, loaded, slot, null, groundItem));
                    }
                  }));
    } catch (IllegalArgumentException exception) {
      plugin
          .getLogger()
          .warning("Ignoring invalid ground-loot reference: " + exception.getMessage());
    }
  }

  private void consumeGroundLootWithState(
      EventInstanceId instanceId,
      EventRuntimeState state,
      int slot,
      Player player,
      Item groundItem) {
    var taken = state.takeSharedLootSlot(slot);
    if (taken.isEmpty()) {
      return;
    }
    var stack = taken.orElseThrow();
    AsyncFutures.discard(
        repository
            .saveStateDurablyAsync(state)
            .whenComplete(
                (ignored, failure) -> {
                  if (player == null) {
                    if (failure != null) {
                      state.restoreSharedLootSlot(slot, stack);
                      fail(instanceId, failure);
                    }
                    return;
                  }
                  playerTaskRunner.accept(
                      player,
                      () -> {
                        if (failure != null || !player.isOnline()) {
                          state.restoreSharedLootSlot(slot, stack);
                          fail(instanceId, failure);
                          return;
                        }
                        giveOrDropOverflow(player, item(stack));
                        entityTaskRunner.accept(
                            groundItem,
                            () -> {
                              if (groundItem.isValid()) {
                                groundItem.remove();
                              }
                            });
                        engine.evaluateTrigger(
                            instanceId,
                            new CoreTriggers.LootItemTakenTrigger(),
                            ExecutionContext.withActor(player, player.getUniqueId()));
                      });
                }));
  }

  private void giveOrDropOverflow(Player player, ItemStack stack) {
    Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
    if (overflow != null && !overflow.isEmpty() && player.getWorld() != null) {
      for (ItemStack leftover : overflow.values()) {
        if (leftover != null && leftover.getAmount() > 0) {
          player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
      }
    }
  }

  private ItemStack item(CoreActions.LootStack stack) {
    for (CustomItemProvider provider : itemProviders) {
      if (provider.isAvailable()) {
        ItemStack custom = provider.resolveItem(stack.material(), stack.amount());
        if (custom != null) {
          return custom;
        }
      }
    }
    String formatted = stack.material().replace("minecraft:", "").toUpperCase(Locale.ROOT);
    Material material = Material.matchMaterial(formatted);
    return new ItemStack(material == null ? Material.DIAMOND : material, stack.amount());
  }

  private void fail(EventInstanceId instanceId, Throwable failure) {
    if (failure != null) {
      plugin.getLogger().warning("Could not durably consume shared loot: " + failure.getMessage());
      engine.failEvent(instanceId, failure);
    }
  }
}
