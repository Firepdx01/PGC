package firepdx.pgc.net.storage;

import firepdx.pgc.net.PGCVisibility;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class SQLiteManager implements StorageManager {
    private final PGCVisibility plugin;
    private Connection connection;

    public SQLiteManager(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try {
                connection();
                synchronized (this) {
                    try (Statement statement = connection.createStatement()) {
                        statement.executeUpdate("""
                                CREATE TABLE IF NOT EXISTS pgc_ranks (
                                    uuid TEXT PRIMARY KEY,
                                    name TEXT NOT NULL,
                                    rank TEXT NOT NULL,
                                    updated_at INTEGER NOT NULL
                                )
                                """);
                    }
                }
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    @Override
    public CompletableFuture<Optional<StoredRank>> loadRank(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                synchronized (this) {
                    try (PreparedStatement statement = connection().prepareStatement(
                            "SELECT uuid, name, rank, updated_at FROM pgc_ranks WHERE uuid = ?")) {
                        statement.setString(1, uuid.toString());
                        try (ResultSet resultSet = statement.executeQuery()) {
                            if (!resultSet.next()) {
                                return Optional.empty();
                            }
                            return Optional.of(readRank(resultSet));
                        }
                    }
                }
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    @Override
    public CompletableFuture<List<StoredRank>> listRanks() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<StoredRank> ranks = new ArrayList<>();
                synchronized (this) {
                    try (PreparedStatement statement = connection().prepareStatement(
                            "SELECT uuid, name, rank, updated_at FROM pgc_ranks ORDER BY updated_at DESC");
                         ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            ranks.add(readRank(resultSet));
                        }
                    }
                }
                return ranks;
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    @Override
    public CompletableFuture<Void> saveRank(UUID uuid, String name, String rankId) {
        return CompletableFuture.runAsync(() -> {
            try {
                synchronized (this) {
                    try (PreparedStatement statement = connection().prepareStatement("""
                            INSERT INTO pgc_ranks(uuid, name, rank, updated_at)
                            VALUES(?, ?, ?, ?)
                            ON CONFLICT(uuid) DO UPDATE SET
                                name = excluded.name,
                                rank = excluded.rank,
                                updated_at = excluded.updated_at
                            """)) {
                        statement.setString(1, uuid.toString());
                        statement.setString(2, name);
                        statement.setString(3, rankId);
                        statement.setLong(4, System.currentTimeMillis());
                        statement.executeUpdate();
                    }
                }
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteRank(UUID uuid) {
        return CompletableFuture.runAsync(() -> {
            try {
                synchronized (this) {
                    try (PreparedStatement statement = connection().prepareStatement("DELETE FROM pgc_ranks WHERE uuid = ?")) {
                        statement.setString(1, uuid.toString());
                        statement.executeUpdate();
                    }
                }
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    @Override
    public synchronized void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not close SQLite connection: " + exception.getMessage());
        } finally {
            connection = null;
        }
    }

    @Override
    public String type() {
        return "sqlite";
    }

    private synchronized Connection connection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            return connection;
        }

        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            throw new SQLException("Could not create plugin data folder.");
        }

        String fileName = plugin.getConfig().getString("storage.sqlite.file", "ranks.db");
        File databaseFile = new File(plugin.getDataFolder(), fileName);
        connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        return connection;
    }

    private StoredRank readRank(ResultSet resultSet) throws SQLException {
        return new StoredRank(
                UUID.fromString(resultSet.getString("uuid")),
                resultSet.getString("name"),
                resultSet.getString("rank"),
                resultSet.getLong("updated_at")
        );
    }
}
