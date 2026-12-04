package io.github.kizio806.spectraevents.platform.bukkit.concurrent;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utility for handling asynchronous task futures without creating dead local stores or discarding
 * futures unsafely.
 */
public final class AsyncFutures {
  private static final Logger LOGGER = Logger.getLogger(AsyncFutures.class.getName());

  private AsyncFutures() {}

  /**
   * Explicitly acknowledges an asynchronous pipeline as handled in background, logging unhandled
   * failures instead of dropping them silently.
   *
   * @param future the asynchronous future to acknowledge
   */
  public static void discard(CompletableFuture<?> future) {
    Objects.requireNonNull(future, "future");
    Objects.requireNonNull(
        future.whenComplete(
            (ignored, throwable) -> {
              if (throwable != null) {
                LOGGER.log(Level.SEVERE, "Unhandled asynchronous task failure", throwable);
              }
            }));
  }
}
