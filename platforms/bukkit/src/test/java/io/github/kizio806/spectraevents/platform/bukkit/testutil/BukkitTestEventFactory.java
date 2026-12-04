package io.github.kizio806.spectraevents.platform.bukkit.testutil;

import java.lang.reflect.Constructor;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPluginLoader;

/** Reflective Bukkit test event and loader factories isolated from production code. */
public final class BukkitTestEventFactory {
  private static final Constructor<PlayerJoinEvent> ADVENTURE_JOIN_CONSTRUCTOR;
  private static final Constructor<PlayerQuitEvent> ADVENTURE_QUIT_CONSTRUCTOR;

  static {
    Constructor<PlayerJoinEvent> joinCtor = null;
    try {
      joinCtor = PlayerJoinEvent.class.getConstructor(Player.class, Component.class);
    } catch (ReflectiveOperationException ignored) {
      // Legacy join constructor fallback
    }
    ADVENTURE_JOIN_CONSTRUCTOR = joinCtor;

    Constructor<PlayerQuitEvent> quitCtor = null;
    try {
      quitCtor = PlayerQuitEvent.class.getConstructor(Player.class, Component.class);
    } catch (ReflectiveOperationException ignored) {
      // Legacy quit constructor fallback
    }
    ADVENTURE_QUIT_CONSTRUCTOR = quitCtor;
  }

  private BukkitTestEventFactory() {}

  public static PlayerJoinEvent createPlayerJoinEvent(Player player) {
    Objects.requireNonNull(player, "player");
    if (ADVENTURE_JOIN_CONSTRUCTOR != null) {
      try {
        return ADVENTURE_JOIN_CONSTRUCTOR.newInstance(player, Component.text("joined"));
      } catch (ReflectiveOperationException ignored) {
        // Fallback to legacy constructor
      }
    }
    try {
      Constructor<PlayerJoinEvent> ctor =
          PlayerJoinEvent.class.getConstructor(Player.class, String.class);
      return ctor.newInstance(player, "joined");
    } catch (ReflectiveOperationException exception) {
      throw new LinkageError("Failed to instantiate PlayerJoinEvent on this platform", exception);
    }
  }

  public static PlayerQuitEvent createPlayerQuitEvent(Player player) {
    Objects.requireNonNull(player, "player");
    if (ADVENTURE_QUIT_CONSTRUCTOR != null) {
      try {
        return ADVENTURE_QUIT_CONSTRUCTOR.newInstance(player, Component.text("left"));
      } catch (ReflectiveOperationException ignored) {
        // Fallback to legacy constructor
      }
    }
    try {
      Constructor<PlayerQuitEvent> ctor =
          PlayerQuitEvent.class.getConstructor(Player.class, String.class);
      return ctor.newInstance(player, "left");
    } catch (ReflectiveOperationException exception) {
      throw new LinkageError("Failed to instantiate PlayerQuitEvent on this platform", exception);
    }
  }

  public static JavaPluginLoader createJavaPluginLoader(Server server) {
    Objects.requireNonNull(server, "server");
    try {
      Constructor<JavaPluginLoader> ctor = JavaPluginLoader.class.getConstructor(Server.class);
      return ctor.newInstance(server);
    } catch (ReflectiveOperationException exception) {
      throw new LinkageError("Failed to reflectively instantiate JavaPluginLoader", exception);
    }
  }

  public static EntityDamageByEntityEvent createEntityDamageByEntityEvent(
      Entity damager, Entity victim, DamageSource damageSource, double damage) {
    Objects.requireNonNull(damager, "damager");
    Objects.requireNonNull(victim, "victim");
    try {
      Constructor<EntityDamageByEntityEvent> ctor =
          EntityDamageByEntityEvent.class.getConstructor(
              Entity.class, Entity.class, DamageCause.class, DamageSource.class, double.class);
      return ctor.newInstance(damager, victim, DamageCause.ENTITY_ATTACK, damageSource, damage);
    } catch (ReflectiveOperationException exception) {
      throw new LinkageError(
          "Failed to reflectively instantiate EntityDamageByEntityEvent", exception);
    }
  }
}
