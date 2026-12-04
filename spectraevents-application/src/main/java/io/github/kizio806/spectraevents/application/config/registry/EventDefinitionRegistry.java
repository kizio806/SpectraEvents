package io.github.kizio806.spectraevents.application.config.registry;

import io.github.kizio806.spectraevents.application.config.spec.EventSpec;
import io.github.kizio806.spectraevents.core.event.definition.EventDefinition;
import io.github.kizio806.spectraevents.core.event.definition.EventDefinitionId;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Stores compiled event definitions keyed by their stable IDs. */
public final class EventDefinitionRegistry {
  private final Map<EventDefinitionId, RegisteredEventDefinition> definitions =
      new LinkedHashMap<>();

  /**
   * Registers a compiled definition.
   *
   * @param definition compiled event definition
   * @param sourceFile authoring source path or name
   * @throws DuplicateEventDefinitionException if the ID is already registered
   */
  public void register(EventDefinition definition, String sourceFile) {
    register(definition, sourceFile, null);
  }

  /**
   * Registers a compiled definition together with the source declaration used for safe overrides.
   */
  public synchronized void register(
      EventDefinition definition, String sourceFile, EventSpec sourceSpec) {
    Objects.requireNonNull(definition, "definition");
    Objects.requireNonNull(sourceFile, "sourceFile");

    EventDefinitionId id = definition.id();
    RegisteredEventDefinition existing = definitions.get(id);
    if (existing != null) {
      throw new DuplicateEventDefinitionException(id, existing.sourceFile(), sourceFile);
    }

    definitions.put(id, new RegisteredEventDefinition(definition, sourceFile, sourceSpec));
  }

  /**
   * Registers or updates a compiled definition in the registry.
   *
   * @param definition compiled event definition
   * @param sourceFile authoring source path or name
   */
  public synchronized void registerOrUpdate(EventDefinition definition, String sourceFile) {
    registerOrUpdate(definition, sourceFile, null);
  }

  /** Updates a definition while retaining its parsed YAML parameter declaration. */
  public synchronized void registerOrUpdate(
      EventDefinition definition, String sourceFile, EventSpec sourceSpec) {
    Objects.requireNonNull(definition, "definition");
    Objects.requireNonNull(sourceFile, "sourceFile");
    RegisteredEventDefinition existing = definitions.get(definition.id());
    if (existing != null && !existing.sourceFile().equals(sourceFile)) {
      throw new DuplicateEventDefinitionException(
          definition.id(), existing.sourceFile(), sourceFile);
    }
    definitions
        .entrySet()
        .removeIf(
            entry ->
                entry.getValue().sourceFile().equals(sourceFile)
                    && !entry.getKey().equals(definition.id()));
    definitions.put(
        definition.id(), new RegisteredEventDefinition(definition, sourceFile, sourceSpec));
  }

  /** Removes definitions whose source files no longer exist after a disk reload. */
  public synchronized void retainSources(Set<String> sourceFiles) {
    Objects.requireNonNull(sourceFiles, "sourceFiles");
    definitions.entrySet().removeIf(entry -> !sourceFiles.contains(entry.getValue().sourceFile()));
  }

  public synchronized Optional<RegisteredEventDefinition> get(EventDefinitionId id) {
    Objects.requireNonNull(id, "id");
    return Optional.ofNullable(definitions.get(id));
  }

  /**
   * Looks up a registered definition by its raw string identifier.
   *
   * @param id raw definition ID string
   * @return the registered definition, or empty when not found
   */
  public Optional<RegisteredEventDefinition> findById(String id) {
    Objects.requireNonNull(id, "id");
    String canonical = "boss-portal".equals(id) ? "boss_portal" : id;
    return get(new EventDefinitionId(canonical));
  }

  public synchronized Collection<RegisteredEventDefinition> getAll() {
    return List.copyOf(definitions.values());
  }

  /** Removes all registered definitions. Used when reloading configuration. */
  public synchronized void clear() {
    definitions.clear();
  }

  public synchronized boolean isEmpty() {
    return definitions.isEmpty();
  }
}
