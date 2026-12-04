package io.github.kizio806.spectraevents.adapter.storage.sqlite;

import io.github.kizio806.spectraevents.application.port.RewardClaimRepository;
import io.github.kizio806.spectraevents.core.event.runtime.EventInstanceId;
import io.github.kizio806.spectraevents.core.gameplay.reward.RewardClaim;
import io.github.kizio806.spectraevents.core.gameplay.reward.RewardClaimStatus;
import io.github.kizio806.spectraevents.core.gameplay.reward.RewardItem;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/** Dedicated SQLite implementation of RewardClaimRepository. */
public final class SQLiteRewardClaimRepository implements RewardClaimRepository {
  private final SQLiteDatabaseManager database;

  public SQLiteRewardClaimRepository(SQLiteDatabaseManager database) {
    this.database = Objects.requireNonNull(database, "database");
  }

  @Override
  public void savePendingDurably(RewardClaim claim) {
    Objects.requireNonNull(claim, "claim");
    if (claim.status() != RewardClaimStatus.PENDING) {
      throw new IllegalArgumentException("Only pending reward claims may be created");
    }
    database.executor().executeAndWait(() -> persistPendingClaim(claim));
  }

  @Override
  public CompletableFuture<Void> savePendingDurablyAsync(RewardClaim claim) {
    Objects.requireNonNull(claim, "claim");
    if (claim.status() != RewardClaimStatus.PENDING) {
      return CompletableFuture.failedFuture(
          new IllegalArgumentException("Only pending reward claims may be created"));
    }
    return database.executor().executeAsync(() -> persistPendingClaim(claim));
  }

  private void persistPendingClaim(RewardClaim claim) {
    String claimSql =
        "INSERT OR IGNORE INTO spectra_reward_claims (claim_id, instance_id, player_uuid, status, created_at, delivered_at) VALUES (?, ?, ?, ?, ?, ?)";
    String itemSql =
        "INSERT INTO spectra_reward_items (claim_id, slot, material, amount) VALUES (?, ?, ?, ?)";
    Connection writerConnection = database.writerConnection();
    try (PreparedStatement claimStatement = writerConnection.prepareStatement(claimSql);
        PreparedStatement itemStatement = writerConnection.prepareStatement(itemSql)) {
      claimStatement.setString(1, claim.id().toString());
      claimStatement.setString(2, claim.instanceId().toString());
      claimStatement.setString(3, claim.playerId().toString());
      claimStatement.setString(4, claim.status().name());
      claimStatement.setLong(5, claim.createdAt().toEpochMilli());
      setNullableLong(
          claimStatement,
          6,
          claim.deliveredAt() == null ? null : claim.deliveredAt().toEpochMilli());
      if (claimStatement.executeUpdate() == 0) {
        database.commitOrThrow();
        return;
      }
      int slot = 0;
      for (RewardItem item : claim.items()) {
        itemStatement.setString(1, claim.id().toString());
        itemStatement.setInt(2, slot++);
        itemStatement.setString(3, item.material());
        itemStatement.setInt(4, item.amount());
        itemStatement.addBatch();
      }
      itemStatement.executeBatch();
      database.commitOrThrow();
    } catch (SQLException exception) {
      database.rollbackQuietly();
      throw new IllegalStateException("Failed to persist reward claim", exception);
    }
  }

  @Override
  public List<RewardClaim> findPending(UUID playerId) {
    Objects.requireNonNull(playerId, "playerId");
    return readRewardClaims(
        "SELECT c.claim_id, c.instance_id, c.player_uuid, c.status, c.created_at, c.delivered_at, "
            + "i.material, i.amount "
            + "FROM spectra_reward_claims c "
            + "LEFT JOIN spectra_reward_items i ON c.claim_id = i.claim_id "
            + "WHERE c.player_uuid = ? AND c.status = ? "
            + "ORDER BY c.created_at, c.claim_id, i.slot",
        statement -> {
          statement.setString(1, playerId.toString());
          statement.setString(2, RewardClaimStatus.PENDING.name());
        });
  }

  @Override
  public CompletableFuture<List<RewardClaim>> findPendingAsync(UUID playerId) {
    UUID nonNullPlayerId = Objects.requireNonNull(playerId, "playerId");
    return CompletableFuture.supplyAsync(() -> findPending(nonNullPlayerId));
  }

  @Override
  public CompletableFuture<List<RewardClaim>> findByStatusAsync(RewardClaimStatus status) {
    RewardClaimStatus nonNullStatus = Objects.requireNonNull(status, "status");
    return CompletableFuture.supplyAsync(
        () ->
            readRewardClaims(
                "SELECT c.claim_id, c.instance_id, c.player_uuid, c.status, c.created_at, c.delivered_at, "
                    + "i.material, i.amount "
                    + "FROM spectra_reward_claims c "
                    + "LEFT JOIN spectra_reward_items i ON c.claim_id = i.claim_id "
                    + "WHERE c.status = ? "
                    + "ORDER BY c.created_at, c.claim_id, i.slot",
                statement -> statement.setString(1, nonNullStatus.name())));
  }

  private List<RewardClaim> readRewardClaims(String sql, SqlStatementBinder binder) {
    java.util.Map<UUID, ClaimAccumulator> grouped = new java.util.LinkedHashMap<>();
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      binder.bind(statement);
      try (ResultSet resultSet = statement.executeQuery()) {
        while (resultSet.next()) {
          UUID claimId = UUID.fromString(resultSet.getString("claim_id"));
          ClaimAccumulator acc = grouped.get(claimId);
          if (acc == null) {
            long deliveredAt = resultSet.getLong("delivered_at");
            boolean deliveredAtMissing = resultSet.wasNull();
            acc =
                new ClaimAccumulator(
                    claimId,
                    new EventInstanceId(UUID.fromString(resultSet.getString("instance_id"))),
                    UUID.fromString(resultSet.getString("player_uuid")),
                    RewardClaimStatus.valueOf(resultSet.getString("status")),
                    Instant.ofEpochMilli(resultSet.getLong("created_at")),
                    deliveredAtMissing ? null : Instant.ofEpochMilli(deliveredAt));
            grouped.put(claimId, acc);
          }
          String material = resultSet.getString("material");
          if (material != null) {
            acc.items.add(new RewardItem(material, resultSet.getInt("amount")));
          }
        }
      }
      List<RewardClaim> claims = new ArrayList<>(grouped.size());
      for (ClaimAccumulator acc : grouped.values()) {
        claims.add(acc.toRewardClaim());
      }
      return List.copyOf(claims);
    } catch (SQLException exception) {
      throw new IllegalStateException("Failed to load pending reward claims", exception);
    }
  }

  @Override
  public boolean beginDelivery(UUID claimId) {
    return transitionRewardClaim(
        Objects.requireNonNull(claimId, "claimId"),
        RewardClaimStatus.PENDING,
        RewardClaimStatus.DELIVERING);
  }

  @Override
  public CompletableFuture<Boolean> beginDeliveryAsync(UUID claimId) {
    UUID nonNullClaimId = Objects.requireNonNull(claimId, "claimId");
    return transitionRewardClaimAsync(
        nonNullClaimId, RewardClaimStatus.PENDING, RewardClaimStatus.DELIVERING);
  }

  @Override
  public boolean returnToPending(UUID claimId) {
    return transitionRewardClaim(
        Objects.requireNonNull(claimId, "claimId"),
        RewardClaimStatus.DELIVERING,
        RewardClaimStatus.PENDING);
  }

  @Override
  public CompletableFuture<Boolean> returnToPendingAsync(UUID claimId) {
    UUID nonNullClaimId = Objects.requireNonNull(claimId, "claimId");
    return transitionRewardClaimAsync(
        nonNullClaimId, RewardClaimStatus.DELIVERING, RewardClaimStatus.PENDING);
  }

  @Override
  public boolean markDelivered(UUID claimId) {
    UUID nonNullClaimId = Objects.requireNonNull(claimId, "claimId");
    AtomicBoolean updated = new AtomicBoolean();
    database
        .executor()
        .executeAndWait(
            () -> {
              String sql =
                  "UPDATE spectra_reward_claims SET status = ?, delivered_at = ? WHERE claim_id = ? AND status = ?";
              try (PreparedStatement statement =
                  database.writerConnection().prepareStatement(sql)) {
                statement.setString(1, RewardClaimStatus.DELIVERED.name());
                statement.setLong(2, System.currentTimeMillis());
                statement.setString(3, nonNullClaimId.toString());
                statement.setString(4, RewardClaimStatus.DELIVERING.name());
                updated.set(statement.executeUpdate() == 1);
                database.commitOrThrow();
              } catch (SQLException exception) {
                database.rollbackQuietly();
                throw new IllegalStateException("Failed to mark reward claim delivered", exception);
              }
            });
    return updated.get();
  }

  @Override
  public CompletableFuture<Boolean> markDeliveredAsync(UUID claimId) {
    UUID nonNullClaimId = Objects.requireNonNull(claimId, "claimId");
    return database
        .executor()
        .supplyAsync(
            () -> {
              String sql =
                  "UPDATE spectra_reward_claims SET status = ?, delivered_at = ? WHERE claim_id = ? AND status = ?";
              try (PreparedStatement statement =
                  database.writerConnection().prepareStatement(sql)) {
                statement.setString(1, RewardClaimStatus.DELIVERED.name());
                statement.setLong(2, System.currentTimeMillis());
                statement.setString(3, nonNullClaimId.toString());
                statement.setString(4, RewardClaimStatus.DELIVERING.name());
                boolean updated = statement.executeUpdate() == 1;
                database.commitOrThrow();
                return updated;
              } catch (SQLException exception) {
                database.rollbackQuietly();
                throw new IllegalStateException("Failed to mark reward claim delivered", exception);
              }
            });
  }

  private boolean transitionRewardClaim(
      UUID claimId, RewardClaimStatus expected, RewardClaimStatus next) {
    AtomicBoolean updated = new AtomicBoolean();
    database
        .executor()
        .executeAndWait(
            () -> {
              String sql =
                  "UPDATE spectra_reward_claims SET status = ? WHERE claim_id = ? AND status = ?";
              try (PreparedStatement statement =
                  database.writerConnection().prepareStatement(sql)) {
                statement.setString(1, next.name());
                statement.setString(2, claimId.toString());
                statement.setString(3, expected.name());
                updated.set(statement.executeUpdate() == 1);
                database.commitOrThrow();
              } catch (SQLException exception) {
                database.rollbackQuietly();
                throw new IllegalStateException("Failed to transition reward claim", exception);
              }
            });
    return updated.get();
  }

  private CompletableFuture<Boolean> transitionRewardClaimAsync(
      UUID claimId, RewardClaimStatus expected, RewardClaimStatus next) {
    return database
        .executor()
        .supplyAsync(
            () -> {
              String sql =
                  "UPDATE spectra_reward_claims SET status = ? WHERE claim_id = ? AND status = ?";
              try (PreparedStatement statement =
                  database.writerConnection().prepareStatement(sql)) {
                statement.setString(1, next.name());
                statement.setString(2, claimId.toString());
                statement.setString(3, expected.name());
                boolean updated = statement.executeUpdate() == 1;
                database.commitOrThrow();
                return updated;
              } catch (SQLException exception) {
                database.rollbackQuietly();
                throw new IllegalStateException("Failed to transition reward claim", exception);
              }
            });
  }

  private static final class ClaimAccumulator {
    private final UUID claimId;
    private final EventInstanceId instanceId;
    private final UUID playerId;
    private final RewardClaimStatus status;
    private final Instant createdAt;
    private final Instant deliveredAt;
    private final List<RewardItem> items = new ArrayList<>();

    private ClaimAccumulator(
        UUID claimId,
        EventInstanceId instanceId,
        UUID playerId,
        RewardClaimStatus status,
        Instant createdAt,
        Instant deliveredAt) {
      this.claimId = claimId;
      this.instanceId = instanceId;
      this.playerId = playerId;
      this.status = status;
      this.createdAt = createdAt;
      this.deliveredAt = deliveredAt;
    }

    private RewardClaim toRewardClaim() {
      return new RewardClaim(claimId, instanceId, playerId, items, status, createdAt, deliveredAt);
    }
  }

  private void setNullableLong(PreparedStatement statement, int index, Long value)
      throws SQLException {
    if (value == null) {
      statement.setNull(index, java.sql.Types.INTEGER);
    } else {
      statement.setLong(index, value);
    }
  }

  @FunctionalInterface
  private interface SqlStatementBinder {
    void bind(PreparedStatement statement) throws SQLException;
  }
}
