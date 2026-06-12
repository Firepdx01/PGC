package firepdx.pgc.net.storage;

import firepdx.pgc.net.PGCVisibility;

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

public final class MySQLManager implements StorageManager {
    private final PGCVisibility plugin;
    private Connection connection;
    private String table;

    public MySQLManager(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try {
                table = sanitizeTableName(plugin.getConfig().getString("storage.mysql.table", "pgc_ranks"));
                connection();
                synchronized (this) {
                    try (Statement statement = connection.createStatement()) {
                        statement.executeUpdate("""
                                CREATE TABLE IF NOT EXISTS `%s` (
                                    uuid VARCHAR(36) PRIMARY KEY,
                                    name VARCHAR(32) NOT NULL,
                                    rank VARCHAR(64) NOT NULL,
                                    updated_at BIGINT NOT NULL
                                )
                                """.formatted(table));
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
                            "SELECT uuid, name, rank, updated_at FROM `" + table + "` WHERE uuid = ?")) {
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
                            "SELECT uuid, name, rank, updated_at FROM `" + table + "` ORDER BY updated_at DESC");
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
                            INSERT INTO `%s`(uuid, name, rank, updated_at)
                            VALUES(?, ?, ?, ?)
                            ON DUPLICATE KEY UPDATE
                                name = VALUES(name),
                                rank = VALUES(rank),
                                updated_at = VALUES(updated_at)
                            """.formatted(table))) {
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
                    try (PreparedStatement statement = connection().prepareStatement("DELETE FROM `" + table + "` WHERE uuid = ?")) {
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
            plugin.getLogger().warning("Could not close MySQL connection: " + exception.getMessage());
        } finally {
            connection = null;
        }
    }

    @Override
    public String type() {
        return "mysql";
    }

    private synchronized Connection connection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            return connection;
        }

        String host = plugin.getConfig().getString("storage.mysql.host", "localhost");
        int port = plugin.getConfig().getInt("storage.mysql.port", 3306);
        String database = plugin.getConfig().getString("storage.mysql.database", "pgc_visibility");
        String username = plugin.getConfig().getString("storage.mysql.username", "root");
        String password = plugin.getConfig().getString("storage.mysql.password", "");
        boolean useSsl = plugin.getConfig().getBoolean("storage.mysql.use-ssl", false);
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=" + useSsl
                + "&autoReconnect=true&characterEncoding=utf8";

        connection = DriverManager.getConnection(url, username, password);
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

    private String sanitizeTableName(String configured) {
        String sanitized = configured == null ? "" : configured.replaceAll("[^A-Za-z0-9_]", "");
        return sanitized.isBlank() ? "pgc_ranks" : sanitized;
    }
}
