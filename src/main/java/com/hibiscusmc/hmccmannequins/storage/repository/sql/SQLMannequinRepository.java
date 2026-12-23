package com.hibiscusmc.hmccmannequins.storage.repository.sql;

import com.hibiscusmc.hmccmannequins.storage.StoredMannequin;
import com.hibiscusmc.hmccmannequins.storage.impl.HikariStorage;
import com.hibiscusmc.hmccmannequins.storage.repository.MannequinRepository;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * A SQL {@link MannequinRepository}.
 */
public class SQLMannequinRepository implements MannequinRepository {
    private static final String TABLE = "hmccmannequins_mannequins";

    private static final String INSERT_QUERY = "INSERT INTO " + TABLE + " (id, owner, type_id, world, x, y, z, placed_at) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
            + "owner = VALUES(owner), type_id = VALUES(type_id), world = VALUES(world), "
            + "x = VALUES(x), y = VALUES(y), z = VALUES(z);";

    private static final String EXISTS_QUERY = "SELECT 1 FROM " + TABLE + " WHERE id = ?;";

    private static final String DELETE_QUERY = "DELETE FROM " + TABLE + " WHERE id = ?;";

    private static final String COUNT_QUERY = "SELECT COUNT(*) FROM " + TABLE + " WHERE owner = ?;";

    private static final String LIST_QUERY = "SELECT * FROM " + TABLE + " WHERE owner = ? ORDER BY placed_at;";

    private static final String FIND_QUERY = "SELECT * FROM " + TABLE + " WHERE id = ?;";

    private final HikariStorage storage;

    private final ExecutorService executor;

    public SQLMannequinRepository(HikariStorage storage, ExecutorService executor) {
        this.storage = storage;
        this.executor = executor;
    }

    @Override
    public @NotNull CompletableFuture<Boolean> insert(@NotNull StoredMannequin mannequin) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = storage.getConnection()) {
                boolean existed = exists(connection, mannequin.id());

                try (PreparedStatement statement = connection.prepareStatement(INSERT_QUERY)) {
                    statement.setBytes(1, toBytes(mannequin.id()));

                    if (mannequin.owner() == null) {
                        statement.setNull(2, Types.BINARY);
                    } else {
                        statement.setBytes(2, toBytes(mannequin.owner()));
                    }

                    statement.setString(3, mannequin.typeId());
                    statement.setString(4, mannequin.world());
                    statement.setDouble(5, mannequin.x());
                    statement.setDouble(6, mannequin.y());
                    statement.setDouble(7, mannequin.z());
                    statement.setTimestamp(8, Timestamp.from(mannequin.placedAt()));
                    statement.executeUpdate();
                }

                return !existed;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to save mannequin " + mannequin.id(), exception);
            }
        }, executor);
    }

    @Override
    public @NotNull CompletableFuture<Boolean> delete(@NotNull UUID id) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = storage.getConnection();
                 PreparedStatement statement = connection.prepareStatement(DELETE_QUERY)) {
                statement.setBytes(1, toBytes(id));

                return statement.executeUpdate() > 0;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to delete mannequin " + id, exception);
            }
        }, executor);
    }

    @Override
    public @NotNull CompletableFuture<Integer> countByOwner(@NotNull UUID owner) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = storage.getConnection();
                 PreparedStatement statement = connection.prepareStatement(COUNT_QUERY)) {
                statement.setBytes(1, toBytes(owner));

                try (ResultSet result = statement.executeQuery()) {
                    return result.next() ? result.getInt(1) : 0;
                }
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to count the mannequins of " + owner, exception);
            }
        }, executor);
    }

    @Override
    public @NotNull CompletableFuture<List<StoredMannequin>> listByOwner(@NotNull UUID owner) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = storage.getConnection();
                 PreparedStatement statement = connection.prepareStatement(LIST_QUERY)) {
                statement.setBytes(1, toBytes(owner));

                List<StoredMannequin> mannequins = new ArrayList<>();

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        mannequins.add(readRow(result));
                    }
                }

                return mannequins;
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to list the mannequins of " + owner, exception);
            }
        }, executor);
    }

    @Override
    public @NotNull CompletableFuture<@Nullable StoredMannequin> find(@NotNull UUID id) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = storage.getConnection();
                 PreparedStatement statement = connection.prepareStatement(FIND_QUERY)) {
                statement.setBytes(1, toBytes(id));

                try (ResultSet result = statement.executeQuery()) {
                    return result.next() ? readRow(result) : null;
                }
            } catch (SQLException exception) {
                throw new RuntimeException("Failed to find mannequin " + id, exception);
            }
        }, executor);
    }

    private boolean exists(Connection connection, UUID id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(EXISTS_QUERY)) {
            statement.setBytes(1, toBytes(id));

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private StoredMannequin readRow(ResultSet result) throws SQLException {
        byte[] owner = result.getBytes("owner");
        Timestamp placedAt = result.getTimestamp("placed_at");

        return new StoredMannequin(
                fromBytes(result.getBytes("id")),
                owner == null ? null : fromBytes(owner),
                result.getString("type_id"),
                result.getString("world"),
                result.getDouble("x"),
                result.getDouble("y"),
                result.getDouble("z"),
                placedAt == null ? Instant.now() : placedAt.toInstant()
        );
    }

    private static byte[] toBytes(UUID uuid) {
        ByteBuffer buffer = ByteBuffer.allocate(16);

        buffer.putLong(uuid.getMostSignificantBits());
        buffer.putLong(uuid.getLeastSignificantBits());

        return buffer.array();
    }

    private static UUID fromBytes(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes);

        return new UUID(buffer.getLong(), buffer.getLong());
    }
}