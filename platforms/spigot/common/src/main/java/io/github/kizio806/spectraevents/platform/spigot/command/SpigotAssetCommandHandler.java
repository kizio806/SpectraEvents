package io.github.kizio806.spectraevents.platform.spigot.command;

import io.github.kizio806.spectraevents.application.asset.AssetPipelineService;
import io.github.kizio806.spectraevents.platform.bukkit.concurrent.AsyncFutures;
import java.util.Objects;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

/** Handles `/spectraevents asset` subcommands on Spigot. */
public final class SpigotAssetCommandHandler implements SpigotSubcommandHandler {

  private final AssetPipelineService assetPipeline;
  private final SpigotCommandHelper helper;
  private final Plugin plugin;

  public SpigotAssetCommandHandler(AssetPipelineService assetPipeline, SpigotCommandHelper helper) {
    this(assetPipeline, helper, null);
  }

  public SpigotAssetCommandHandler(
      AssetPipelineService assetPipeline, SpigotCommandHelper helper, Plugin plugin) {
    this.assetPipeline = Objects.requireNonNull(assetPipeline, "assetPipeline");
    this.helper = Objects.requireNonNull(helper, "helper");
    this.plugin = plugin;
  }

  @Override
  public void execute(CommandSender sender, String[] arguments) {
    helper.require(sender, "spectraevents.admin.assets.build");
    if (arguments.length > 0 && "build".equalsIgnoreCase(arguments[0])) {
      AsyncFutures.discard(
          assetPipeline
              .buildAssetsAsync()
              .whenComplete(
                  (ignored, error) ->
                      runSync(
                          () -> {
                            if (error != null) {
                              String msg =
                                  error.getCause() != null
                                      ? error.getCause().getMessage()
                                      : error.getMessage();
                              helper.send(
                                  sender,
                                  "command.spigot.failed",
                                  java.util.Map.of("reason", msg != null ? msg : "unknown error"));
                            } else {
                              helper.send(sender, "command.assets.build-complete");
                            }
                          })));
      return;
    }
    helper.send(sender, "command.assets.usage");
  }

  private void runSync(Runnable task) {
    if (plugin != null && plugin.getServer() != null && plugin.isEnabled()) {
      plugin.getServer().getScheduler().runTask(plugin, task);
    } else {
      task.run();
    }
  }

  @Override
  public java.util.List<String> tabComplete(CommandSender sender, String[] arguments) {
    if (arguments.length == 1) {
      return helper.matches(arguments[0], "build");
    }
    return java.util.List.of();
  }
}
