package io.github.kizio806.spectraevents.application.integration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Central registry for tracking optional plugin integrations. */
public final class IntegrationRegistry {
  private final Map<String, IntegrationInfo> integrations = new LinkedHashMap<>();

  public record IntegrationInfo(String name, IntegrationState state, String details) {
    public IntegrationInfo {
      Objects.requireNonNull(name, "name");
      Objects.requireNonNull(state, "state");
    }
  }

  public synchronized void register(String name, IntegrationState state, String details) {
    integrations.put(name.toLowerCase(Locale.ROOT), new IntegrationInfo(name, state, details));
  }

  public synchronized Optional<IntegrationInfo> get(String name) {
    return Optional.ofNullable(integrations.get(name.toLowerCase(Locale.ROOT)));
  }

  public synchronized Map<String, IntegrationInfo> getAll() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(integrations));
  }

  public synchronized long activeCount() {
    return integrations.values().stream().filter(i -> i.state() == IntegrationState.ACTIVE).count();
  }

  public long enabledCount() {
    return activeCount();
  }
}
