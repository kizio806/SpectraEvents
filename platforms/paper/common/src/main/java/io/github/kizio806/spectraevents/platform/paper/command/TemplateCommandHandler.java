package io.github.kizio806.spectraevents.platform.paper.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kizio806.spectraevents.application.SpectraEventsApplication;
import io.github.kizio806.spectraevents.application.template.OfficialEventBundles;
import io.github.kizio806.spectraevents.application.template.SpectraBundleInstaller;
import io.github.kizio806.spectraevents.platform.bukkit.concurrent.AsyncFutures;
import io.github.kizio806.spectraevents.platform.bukkit.config.BukkitDefinitionConfigBootstrap;
import io.github.kizio806.spectraevents.platform.paper.scheduler.RegionTaskScheduler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

/** Installs bundled event templates without requiring filesystem copy steps from an operator. */
final class TemplateCommandHandler {
  private static final List<String> BUNDLED_TEMPLATES = OfficialEventBundles.ids();

  private final Plugin plugin;
  private final SpectraEventsApplication application;
  private final BukkitDefinitionConfigBootstrap definitions;
  private final RegionTaskScheduler scheduler;
  private final Executor asyncExecutor;

  TemplateCommandHandler(
      Plugin plugin,
      SpectraEventsApplication application,
      BukkitDefinitionConfigBootstrap definitions,
      RegionTaskScheduler scheduler) {
    this(plugin, application, definitions, scheduler, ForkJoinPool.commonPool());
  }

  TemplateCommandHandler(
      Plugin plugin,
      SpectraEventsApplication application,
      BukkitDefinitionConfigBootstrap definitions,
      RegionTaskScheduler scheduler,
      Executor asyncExecutor) {
    this.plugin = Objects.requireNonNull(plugin, "plugin");
    this.application = Objects.requireNonNull(application, "application");
    this.definitions = Objects.requireNonNull(definitions, "definitions");
    this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
  }

  LiteralArgumentBuilder<CommandSourceStack> build() {
    return Commands.literal("template")
        .requires(source -> allowed(source.getSender()))
        .then(Commands.literal("list").executes(this::list))
        .then(
            Commands.literal("install")
                .then(
                    Commands.argument("id", StringArgumentType.word())
                        .suggests(
                            (context, builder) -> {
                              BUNDLED_TEMPLATES.forEach(builder::suggest);
                              return builder.buildFuture();
                            })
                        .executes(this::install)));
  }

  private int list(CommandContext<CommandSourceStack> context) {
    context
        .getSource()
        .getSender()
        .sendMessage(
            Component.text(
                "Bundled templates: " + String.join(", ", BUNDLED_TEMPLATES), NamedTextColor.AQUA));
    return 1;
  }

  private int install(CommandContext<CommandSourceStack> context) {
    CommandSender sender = context.getSource().getSender();
    String id = StringArgumentType.getString(context, "id");
    if (!BUNDLED_TEMPLATES.contains(id)) {
      sender.sendMessage(Component.text("Unknown bundled template: " + id, NamedTextColor.RED));
      return 0;
    }
    sender.sendMessage(Component.text("Installing template " + id + "…", NamedTextColor.YELLOW));
    AsyncFutures.discard(
        CompletableFuture.runAsync(
                () -> {
                  try {
                    Path archive =
                        plugin
                            .getDataFolder()
                            .toPath()
                            .resolve("templates")
                            .resolve(id + ".spectra.zip");
                    new SpectraBundleInstaller(
                            plugin.getDataFolder().toPath(), plugin.getPluginMeta().getVersion())
                        .install(archive);
                    application.assetPipelineService().buildAssets();
                    var result = definitions.reloadFromDisk();
                    if (!result.failures().isEmpty()) {
                      throw new IllegalStateException(
                          "Definition reload failed: " + result.failures());
                    }
                  } catch (IOException | RuntimeException exception) {
                    throw new IllegalStateException("Could not install template " + id, exception);
                  }
                },
                asyncExecutor)
            .whenComplete(
                (ignored, failure) ->
                    scheduler.executeGlobal(
                        () ->
                            sender.sendMessage(
                                failure == null
                                    ? Component.text(
                                        "Template " + id + " is installed and validated.",
                                        NamedTextColor.GREEN)
                                    : Component.text(
                                        "Template installation failed: " + message(failure),
                                        NamedTextColor.RED)))));
    return 1;
  }

  private static boolean allowed(CommandSender sender) {
    return sender.hasPermission("spectraevents.template")
        || sender.hasPermission("spectraevents.admin")
        || sender.isOp();
  }

  private static String message(Throwable failure) {
    Throwable cause = failure.getCause() == null ? failure : failure.getCause();
    return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
  }
}
