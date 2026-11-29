package io.github.whyshallow.nickcore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import org.bukkit.plugin.java.JavaPlugin;

final class NickStorage {
    @FunctionalInterface
    private interface SqlTask<T> {
        T run() throws SQLException;
    }

    record PlayerRecord(UUID uuid, String username, String nickname) {
    }

    private final JavaPlugin plugin;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "NickCore-SQLite");
        thread.setDaemon(true);
        return thread;
    });
    private final ConcurrentHashMap<UUID, String> knownNames = new ConcurrentHashMap<>();
    private final CompletableFuture<Void> initialized = new CompletableFuture<>();
    private volatile Connection connection;

    NickStorage(JavaPlugin plugin, Path databaseFile) {
        this.plugin = plugin;
        executor.execute(() -> {
            try {
                Path parent = databaseFile.toAbsolutePath().getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.toAbsolutePath());
                try (var statement = connection.createStatement()) {
                    statement.execute("PRAGMA busy_timeout = 5000");
                    statement.execute("""
                            CREATE TABLE IF NOT EXISTS players (
                                uuid TEXT PRIMARY KEY NOT NULL,
                                username TEXT NOT NULL COLLATE NOCASE,
                                nickname TEXT,
                                last_seen INTEGER NOT NULL DEFAULT 0
                            )
                            """);
                }
                ensureLastSeenColumn();
                try (var statement = connection.createStatement();
                     ResultSet rows = statement.executeQuery("SELECT uuid, username FROM players")) {
                    while (rows.next()) {
                        knownNames.put(UUID.fromString(rows.getString("uuid")), rows.getString("username"));
                    }
                }
                initialized.complete(null);
            } catch (SQLException | IOException | IllegalArgumentException exception) {
                closeConnectionAfterInitializationFailure(exception);
                initialized.completeExceptionally(exception);
            }
        });
    }

    CompletableFuture<Optional<String>> recordJoin(UUID uuid, String username) {
        return submit(() -> {
            try (PreparedStatement upsert = connection.prepareStatement("""
                    INSERT INTO players (uuid, username, last_seen) VALUES (?, ?, ?)
                    ON CONFLICT(uuid) DO UPDATE SET
                        username = excluded.username,
                        last_seen = excluded.last_seen
                    """)) {
                upsert.setString(1, uuid.toString());
                upsert.setString(2, username);
                upsert.setLong(3, System.currentTimeMillis());
                upsert.executeUpdate();
            }
            knownNames.put(uuid, username);

            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT nickname FROM players WHERE uuid = ?"
            )) {
                query.setString(1, uuid.toString());
                try (ResultSet row = query.executeQuery()) {
                    return row.next() ? Optional.ofNullable(row.getString("nickname")) : Optional.empty();
                }
            }
        });
    }

    CompletableFuture<Optional<PlayerRecord>> findPlayer(String username) {
        return submit(() -> {
            try (PreparedStatement query = connection.prepareStatement("""
                    SELECT uuid, username, nickname FROM players
                    WHERE username = ? COLLATE NOCASE
                    ORDER BY last_seen DESC, rowid DESC
                    LIMIT 1
                    """)) {
                query.setString(1, username);
                try (ResultSet row = query.executeQuery()) {
                    if (!row.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new PlayerRecord(
                            UUID.fromString(row.getString("uuid")),
                            row.getString("username"),
                            row.getString("nickname")
                    ));
                }
            }
        });
    }

    CompletableFuture<Void> setNickname(UUID uuid, String username, String nickname) {
        return submit(() -> {
            try (PreparedStatement upsert = connection.prepareStatement("""
                    INSERT INTO players (uuid, username, nickname) VALUES (?, ?, ?)
                    ON CONFLICT(uuid) DO UPDATE SET username = excluded.username, nickname = excluded.nickname
                    """)) {
                upsert.setString(1, uuid.toString());
                upsert.setString(2, username);
                upsert.setString(3, nickname);
                upsert.executeUpdate();
            }
            knownNames.put(uuid, username);
            return null;
        });
    }

    CompletableFuture<Void> resetNickname(UUID uuid) {
        return submit(() -> {
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE players SET nickname = NULL WHERE uuid = ?"
            )) {
                update.setString(1, uuid.toString());
                update.executeUpdate();
            }
            return null;
        });
    }

    List<String> knownNames() {
        return new ArrayList<>(knownNames.values());
    }

    CompletableFuture<Void> initialized() {
        return initialized;
    }

    CompletableFuture<Void> closeAsync() {
        CompletableFuture<Void> closed = new CompletableFuture<>();
        initialized.handle((ignored, failure) -> null).whenComplete((ignored, failure) -> {
            try {
                executor.execute(() -> {
                    try {
                        if (connection != null && !connection.isClosed()) {
                            connection.close();
                        }
                        closed.complete(null);
                    } catch (SQLException exception) {
                        closed.completeExceptionally(exception);
                    }
                });
                executor.shutdown();
            } catch (RejectedExecutionException exception) {
                closed.completeExceptionally(exception);
            }
        });
        return closed;
    }

    private <T> CompletableFuture<T> submit(SqlTask<T> operation) {
        return initialized.thenCompose(ignored -> {
            CompletableFuture<T> result = new CompletableFuture<>();
            try {
                executor.execute(() -> {
                    try {
                        result.complete(operation.run());
                    } catch (SQLException | RuntimeException exception) {
                        result.completeExceptionally(exception);
                    }
                });
            } catch (RejectedExecutionException exception) {
                result.completeExceptionally(exception);
            }
            return result;
        });
    }

    private void closeConnectionAfterInitializationFailure(Exception original) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException closeException) {
            original.addSuppressed(closeException);
        }
    }

    private void ensureLastSeenColumn() throws SQLException {
        try (var statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(players)")) {
            while (columns.next()) {
                if ("last_seen".equalsIgnoreCase(columns.getString("name"))) {
                    return;
                }
            }
        }
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE players ADD COLUMN last_seen INTEGER NOT NULL DEFAULT 0");
        }
    }
}
