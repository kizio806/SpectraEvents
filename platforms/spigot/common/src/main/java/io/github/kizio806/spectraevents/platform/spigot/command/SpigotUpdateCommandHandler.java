package io.github.kizio806.spectraevents.platform.spigot.command;

import io.github.kizio806.spectraevents.application.update.UpdateService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

/** Handles `/spectraevents update` subcommands on Spigot. */
public final class SpigotUpdateCommandHandler implements SpigotSubcommandHandler {

  private final UpdateService updateService;
  private final SpigotCommandHelper helper;
  private final Plugin plugin;

  public SpigotUpdateCommandHandler(UpdateService updateService, SpigotCommandHelper helper) {
    this(updateService, helper, null);
  }

  public SpigotUpdateCommandHandler(
      UpdateService updateService, SpigotCommandHelper helper, Plugin plugin) {
    this.updateService = Objects.requireNonNull(updateService, "updateService");
    this.helper = Objects.requireNonNull(helper, "helper");
    this.plugin = plugin;
  }

  @Override
  public void execute(CommandSender sender, String[] arguments) {
    helper.require(sender, "spectraevents.update.check");
    if (arguments.length > 0 && "check".equalsIgnoreCase(arguments[0])) {
      helper.send(sender, "command.update.checking");
      updateService
          .checkNow("stable")
          .thenAccept(
              info ->
                  runSync(
                      () -> {
                        if (info == null || !info.updateAvailable()) {
                          String current = info != null ? info.currentVersion() : "unknown";
                          helper.send(sender, "command.update.current", Map.of("version", current));
                        } else {
                          helper.send(
                              sender,
                              "command.update.available",
                              Map.of(
                                  "current",
                                  info.currentVersion(),
                                  "latest",
                                  info.latestVersion()));
                        }
                      }))
          .exceptionally(
              ex -> {
                runSync(
                    () ->
                        helper.send(
                            sender,
                            "command.update.failed",
                            Map.of(
                                "reason", ex.getMessage() != null ? ex.getMessage() : "unknown")));
                return null;
              });
      return;
    }
    helper.send(sender, "command.update.usage");
  }

  private void runSync(Runnable task) {
    if (plugin != null && plugin.getServer() != null && plugin.isEnabled()) {
      plugin.getServer().getScheduler().runTask(plugin, task);
    } else {
      task.run();
    }
  }

  @Override
  public List<String> tabComplete(CommandSender sender, String[] arguments) {
    if (arguments.length == 1) {
      return helper.matches(arguments[0], "check");
    }
    return List.of();
  }
}
