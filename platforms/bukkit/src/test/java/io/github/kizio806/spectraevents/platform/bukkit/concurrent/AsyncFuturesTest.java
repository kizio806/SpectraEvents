package io.github.kizio806.spectraevents.platform.bukkit.concurrent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class AsyncFuturesTest {
  private static final Logger ASYNC_FUTURES_LOGGER = Logger.getLogger(AsyncFutures.class.getName());

  @Test
  void shouldDiscardNonNullFutureWithoutException() {
    CompletableFuture<String> future = CompletableFuture.completedFuture("test");
    assertDoesNotThrow(() -> AsyncFutures.discard(future));
  }

  @Test
  void shouldLogSevereRecordWhenFutureFails() {
    List<LogRecord> records = new ArrayList<>();
    Handler handler =
        new Handler() {
          @Override
          public void publish(LogRecord record) {
            records.add(record);
          }

          @Override
          public void flush() {}

          @Override
          public void close() {}
        };
    ASYNC_FUTURES_LOGGER.addHandler(handler);
    try {
      CompletableFuture<String> failed =
          CompletableFuture.failedFuture(new IllegalStateException("boom"));
      AsyncFutures.discard(failed);
      assertEquals(1, records.size());
      assertEquals(Level.SEVERE, records.get(0).getLevel());
    } finally {
      ASYNC_FUTURES_LOGGER.removeHandler(handler);
    }
  }

  @Test
  void shouldRejectNullFuture() {
    assertThrows(NullPointerException.class, () -> AsyncFutures.discard(null));
  }
}
