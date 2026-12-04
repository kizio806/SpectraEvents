package io.github.kizio806.spectraevents.platform.paper;

import io.github.kizio806.spectraevents.adapter.storage.sqlite.SQLiteEventInstanceRepository;
import io.github.kizio806.spectraevents.adapter.update.http.HttpUpdateAdapter;
import io.github.kizio806.spectraevents.application.SpectraEventsApplication;
import io.github.kizio806.spectraevents.application.config.DataDirectoryLayout;
import io.github.kizio806.spectraevents.application.config.locale.LocaleCatalog;
import io.github.kizio806.spectraevents.application.integration.IntegrationInitializationContext;
import io.github.kizio806.spectraevents.application.integration.IntegrationRegistry;
import io.github.kizio806.spectraevents.application.model.animation.runtime.ModelAnimationActionService;
import io.github.kizio806.spectraevents.application.update.UpdateService;
import io.github.kizio806.spectraevents.platform.bukkit.asset.delivery.BukkitResourcePackDeliveryBootstrap;
import io.github.kizio806.spectraevents.platform.bukkit.common.BukkitLifecycleReporter;
import io.github.kizio806.spectraevents.platform.bukkit.concurrent.AsyncFutures;
import io.github.kizio806.spectraevents.platform.bukkit.config.BukkitDefinitionConfigBootstrap;
import io.github.kizio806.spectraevents.platform.bukkit.config.BukkitEventSettingsStore;
import io.github.kizio806.spectraevents.platform.bukkit.gui.AdminGuiController;
import io.github.kizio806.spectraevents.platform.bukkit.integration.BukkitIntegrationManager;
import io.github.kizio806.spectraevents.platform.bukkit.lifecycle.BukkitBootstrapLifecycle;
import io.github.kizio806.spectraevents.platform.bukkit.loot.BukkitSharedLootListener;
import io.github.kizio806.spectraevents.platform.paper.action.PaperActionAdapter;
import io.github.kizio806.spectraevents.platform.paper.asset.delivery.PaperPlayerResourcePackAdapter;
import io.github.kizio806.spectraevents.platform.paper.command.SpectraMainCommand;
import io.github.kizio806.spectraevents.platform.paper.common.PaperCapabilityQuery;
import io.github.kizio806.spectraevents.platform.paper.common.PaperStartupLogger;
import io.github.kizio806.spectraevents.platform.paper.interaction.PaperEntityDeathRouter;
import io.github.kizio806.spectraevents.platform.paper.interaction.PaperInteractionRouter;
import io.github.kizio806.spectraevents.platform.paper.lifecycle.PaperEntityReconciler;
import io.github.kizio806.spectraevents.platform.paper.lifecycle.PaperResourceCleaner;
import io.github.kizio806.spectraevents.platform.paper.render.PaperModelRenderer;
import io.github.kizio806.spectraevents.platform.paper.scheduler.PaperEventTaskScheduler;
import io.github.kizio806.spectraevents.platform.paper.scheduler.PaperRegionTaskScheduler;
import io.github.kizio806.spectraevents.platform.paper.update.UpdateNotificationListener;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Composition Root for the Paper platform family. */
public final class PaperBootstrap implements BukkitBootstrapLifecycle {
  private final org.bukkit.plugin.java.JavaPlugin plugin;
  private SpectraEventsApplication application;
  private PaperModelRenderer renderer;
  private PaperEventTaskScheduler eventTaskScheduler;
  private PaperRegionTaskScheduler regionScheduler;
  private PaperResourceCleaner cleaner;
  private PaperActionAdapter actionAdapter;
  private BukkitDefinitionConfigBootstrap definitionConfigBootstrap;
  private SQLiteEventInstanceRepository sqliteRepository;
  private IntegrationRegistry integrationRegistry;
  private UpdateService updateService;
  private BukkitEventSettingsStore eventSettingsStore;
  private CompletableFuture<Void> updateCheck;
  private CompletableFuture<Void> resourcePackDelivery;

  public PaperBootstrap(org.bukkit.plugin.java.JavaPlugin plugin) {
    this.plugin = plugin;
  }

  public void enable() {
    long startedAt = System.nanoTime();
    PaperStartupLogger startupLogger = new PaperStartupLogger(plugin);
    startupLogger.printBanner(
        plugin.getPluginMeta().getVersion(),
        plugin.getServer().getName(),
        plugin.getServer().getMinecraftVersion());
    eventTaskScheduler = new PaperEventTaskScheduler(plugin);
    regionScheduler = new PaperRegionTaskScheduler(plugin);

    integrationRegistry = new IntegrationRegistry();
    BukkitIntegrationManager integrationManager = new BukkitIntegrationManager(integrationRegistry);
    integrationManager.detectAll();

    renderer =
        new PaperModelRenderer(
            plugin,
            io.github.kizio806.spectraevents.platform.bukkit.lifecycle.BukkitBootstrapSupport
                .defaultCustomItemProvider());
    cleaner = new PaperResourceCleaner(renderer, eventTaskScheduler);

    DataDirectoryLayout dataLayout =
        io.github.kizio806.spectraevents.platform.bukkit.lifecycle.BukkitBootstrapSupport
            .prepareDataDirectory(plugin.getDataFolder().toPath());
    eventSettingsStore = new BukkitEventSettingsStore(plugin);
    LocaleCatalog locales;
    try {
      locales =
          new io.github.kizio806.spectraevents.application.config.locale.FileSystemLocaleLoader(
                  dataLayout.root())
              .loadCatalog(eventSettingsStore.locale());
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not prepare the SpectraEvents locale catalog", exception);
    }
    Path dbPath = dataLayout.databaseFile();
    sqliteRepository = new SQLiteEventInstanceRepository(dbPath);
    sqliteRepository.initialize();
    startupLogger.storage(dbPath, sqliteRepository.findAll().size());

    actionAdapter = new PaperActionAdapter(regionScheduler, cleaner, locales);
    PaperEntityReconciler reconciler = new PaperEntityReconciler(plugin, cleaner);

    application =
        new SpectraEventsApplication(
            new BukkitLifecycleReporter(plugin),
            eventTaskScheduler,
            actionAdapter,
            sqliteRepository,
            reconciler,
            new PaperCapabilityQuery(),
            renderer);

    io.github.kizio806.spectraevents.adapter.blockbench.BlockbenchProjectReader bbReader =
        new io.github.kizio806.spectraevents.adapter.blockbench.BlockbenchProjectReader();
    io.github.kizio806.spectraevents.application.asset.ResourcePackBuilder rpBuilder =
        new io.github.kizio806.spectraevents.application.asset.ResourcePackBuilder(
            dataLayout.resourcePackCacheDirectory());
    io.github.kizio806.spectraevents.application.asset.AssetTargetProfile assetTargetProfile =
        io.github.kizio806.spectraevents.application.asset.AssetTargetProfile.forMinecraftVersion(
            plugin.getServer().getMinecraftVersion());
    io.github.kizio806.spectraevents.application.asset.AssetPipelineService assetPipelineService =
        new io.github.kizio806.spectraevents.application.asset.AssetPipelineService(
            bbReader,
            rpBuilder,
            plugin.getDataFolder().toPath().resolve("assets").resolve("source"),
            assetTargetProfile,
            new io.github.kizio806.spectraevents.application.asset.ImportedAssetModelRegistrar(
                application.modelCompiler(),
                application.modelDefinitionRegistry(),
                application.animationDefinitionRegistry()));
    application.setAssetPipelineService(assetPipelineService);
    resourcePackDelivery =
        BukkitResourcePackDeliveryBootstrap.configure(
            plugin,
            plugin.getPluginMeta().getVersion(),
            assetTargetProfile,
            locales,
            (service, settings) ->
                new PaperPlayerResourcePackAdapter(
                    service,
                    plugin.getPluginMeta().getVersion(),
                    assetTargetProfile,
                    settings.sourceConfigId(),
                    locales));
    actionAdapter.setModelRuntimeService(application.modelRuntimeService());
    actionAdapter.setModelAnimationActionService(
        new ModelAnimationActionService(
            application.modelRuntimeService(), application.animationRuntimeService()));

    extractBundledTemplates();
    AsyncFutures.discard(assetPipelineService.buildAssetsAsync());

    definitionConfigBootstrap =
        new BukkitDefinitionConfigBootstrap(plugin, application.definitionLoader());

    try {
      definitionConfigBootstrap.ensureDefaultConfiguration();
      var definitionLoadResult = definitionConfigBootstrap.loadFromDisk();
      definitionConfigBootstrap.logLoadResult(definitionLoadResult);
      io.github.kizio806.spectraevents.application.service.EntityReconciliationReport report =
          application.reconciliationService().reconcileAll();
      application.setLastReconciliationReport(report);
      List<String> definitionIds =
          application.definitionRegistry().getAll().stream()
              .map(registered -> registered.definition().id().value())
              .toList();
      startupLogger.definitions(definitionIds, definitionLoadResult.failures().size());
      if (definitionIds.isEmpty()) {
        plugin
            .getLogger()
            .info(
                "No active event definitions are installed. Install a template with "
                    + "/spectraevents template install metin.");
      }
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException(
          "Cannot safely enable SpectraEvents: definitions or entity reconciliation failed",
          exception);
    }

    io.github.kizio806.spectraevents.platform.bukkit.config.BukkitScheduleBootstrapHelper
        .loadAndRegisterSchedules(dataLayout.schedulesFile(), application, plugin.getLogger());

    application.start();

    IntegrationInitializationContext integrationContext =
        new IntegrationInitializationContext(application, sqliteRepository, plugin.getLogger());
    integrationManager.initializeModules(plugin, integrationContext);
    startupLogger.integrations(integrationRegistry);

    Path updateDir = plugin.getDataFolder().toPath().resolve("update");
    HttpUpdateAdapter updateAdapter = new HttpUpdateAdapter(updateDir);
    updateService = new UpdateService(plugin.getPluginMeta().getVersion(), updateAdapter);
    startupLogger.checkingForUpdates();
    updateCheck =
        updateService
            .checkNow("stable")
            .thenAccept(
                info -> {
                  if (info.updateAvailable()) {
                    plugin
                        .getLogger()
                        .info(
                            "Update available: "
                                + info.currentVersion()
                                + " -> "
                                + info.latestVersion()
                                + ". Run /spectraevents update info");
                  }
                })
            .exceptionally(
                exception -> {
                  plugin
                      .getLogger()
                      .warning("Could not check for updates: " + exception.getMessage());
                  return null;
                });
    org.bukkit.Bukkit.getPluginManager()
        .registerEvents(new UpdateNotificationListener(updateService, locales), plugin);

    AdminGuiController guiController =
        new AdminGuiController(
            application.definitionRegistry(),
            sqliteRepository,
            application.stateStore(),
            integrationRegistry,
            updateService,
            application.orchestrationService(),
            eventSettingsStore,
            locales);
    org.bukkit.Bukkit.getPluginManager().registerEvents(guiController, plugin);

    PaperInteractionRouter interactionRouter =
        new PaperInteractionRouter(
            application.orchestrationService(), application.executionEngine(), locales);

    PaperEntityDeathRouter entityDeathRouter =
        new PaperEntityDeathRouter(
            application.orchestrationService(), application.executionEngine());

    org.bukkit.Bukkit.getPluginManager().registerEvents(interactionRouter, plugin);
    org.bukkit.Bukkit.getPluginManager()
        .registerEvents(
            new BukkitSharedLootListener(
                plugin,
                sqliteRepository,
                application.executionEngine(),
                (player, task) -> player.getScheduler().execute(plugin, task, null, 1),
                (entity, task) -> entity.getScheduler().execute(plugin, task, null, 1),
                actionAdapter.itemProviders()),
            plugin);
    org.bukkit.Bukkit.getPluginManager().registerEvents(entityDeathRouter, plugin);
    org.bukkit.Bukkit.getPluginManager().registerEvents(actionAdapter.bossBarManager(), plugin);
    org.bukkit.Bukkit.getPluginManager().registerEvents(actionAdapter.scoreboardManager(), plugin);

    SpectraMainCommand mainCommand =
        new SpectraMainCommand(
            plugin,
            application.orchestrationService(),
            application.definitionRegistry(),
            sqliteRepository,
            definitionConfigBootstrap,
            integrationRegistry,
            updateService,
            guiController,
            application,
            eventSettingsStore,
            actionAdapter,
            regionScheduler,
            dataLayout.schedulesFile(),
            locales);

    try {
      plugin
          .getLifecycleManager()
          .registerEventHandler(
              LifecycleEvents.COMMANDS,
              event -> {
                event
                    .registrar()
                    .register(
                        mainCommand.buildCommand().build(),
                        "SpectraEvents management command",
                        List.of("se"));
              });
    } catch (Exception | LinkageError registrationError) {
      plugin
          .getLogger()
          .warning(
              "Could not register LifecycleEvents.COMMANDS handler: "
                  + registrationError.getMessage());
    }

    startupLogger.enabled((System.nanoTime() - startedAt) / 1_000_000L);
  }

  public void disable() {
    if (updateCheck != null) {
      updateCheck.cancel(true);
      updateCheck = null;
    }
    if (resourcePackDelivery != null) {
      resourcePackDelivery.cancel(true);
      resourcePackDelivery = null;
    }
    if (actionAdapter != null) {
      actionAdapter.cleanupAll();
      actionAdapter = null;
    } else if (cleaner != null) {
      cleaner.cleanupAll();
    }
    if (application != null) {
      application.stop();
      application = null;
      sqliteRepository = null;
    } else if (sqliteRepository != null) {
      sqliteRepository.close();
      sqliteRepository = null;
    }
    plugin.getLogger().info("SpectraEvents disabled cleanly.");
  }

  @Override
  public void onEnable() {
    enable();
  }

  @Override
  public void onDisable() {
    disable();
  }

  private void extractBundledTemplates() {
    for (String id :
        io.github.kizio806.spectraevents.application.template.OfficialEventBundles.ids()) {
      String resourcePath =
          io.github.kizio806.spectraevents.application.template.OfficialEventBundles.resourcePath(
              id);
      Path target = plugin.getDataFolder().toPath().resolve(resourcePath);
      if (!java.nio.file.Files.exists(target)) {
        plugin.saveResource(resourcePath, false);
      }
    }
  }
}
