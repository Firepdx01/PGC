package firepdx.pgc.net.managers;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.storage.StorageManager;
import firepdx.pgc.net.utils.RankUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class RankManager {
    private final PGCVisibility plugin;
    private final Map<UUID, String> rankCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> nameCache = new ConcurrentHashMap<>();
    private final Set<UUID> explicitRanks = ConcurrentHashMap.newKeySet();
    private StorageManager storageManager;

    public RankManager(PGCVisibility plugin, StorageManager storageManager) {
        this.plugin = plugin;
        this.storageManager = storageManager;
    }

    public void setStorageManager(StorageManager storageManager) {
        this.storageManager = storageManager;
    }

    public CompletableFuture<Void> loadStoredRanks() {
        return storageManager.listRanks().thenAccept(storedRanks -> {
            for (UUID uuid : explicitRanks) {
                rankCache.remove(uuid);
            }
            explicitRanks.clear();

            for (StorageManager.StoredRank storedRank : storedRanks) {
                String rankId = RankUtil.normalize(storedRank.rankId());
                if (!plugin.getConfigManager().findRank(rankId).isPresent()) {
                    continue;
                }
                rankCache.put(storedRank.uuid(), rankId);
                nameCache.put(storedRank.uuid(), storedRank.name());
                explicitRanks.add(storedRank.uuid());
            }
        });
    }

    public CompletableFuture<Void> loadPlayer(Player player) {
        return loadPlayer(player, true);
    }

    public CompletableFuture<Void> loadPlayer(Player player, boolean broadcastJoin) {
        UUID uuid = player.getUniqueId();
        rememberName(player);

        return storageManager.loadRank(uuid)
                .exceptionally(throwable -> {
                    plugin.getLogger().warning("Could not load rank for " + player.getName() + ": " + throwable.getMessage());
                    return Optional.empty();
                })
                .thenAccept(storedRank -> storedRank.ifPresentOrElse(rank -> {
                    String rankId = RankUtil.normalize(rank.rankId());
                    if (plugin.getConfigManager().findRank(rankId).isPresent()) {
                        rankCache.put(uuid, rankId);
                        explicitRanks.add(uuid);
                    }
                }, () -> {
                    rankCache.remove(uuid);
                    explicitRanks.remove(uuid);
                }))
                .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> {
                    syncFromPermissions(player);
                    plugin.getVisibilityManager().releaseJoinProtection(player);
                    plugin.getVisibilityManager().refreshPlayer(player);
                    if (broadcastJoin) {
                        plugin.getVisibilityManager().broadcastJoinMessage(player);
                    }
                }));
    }

    public void setRank(OfflinePlayer player, String rankId) {
        String normalizedRank = RankUtil.normalize(rankId);
        String name = player.getName() == null ? player.getUniqueId().toString() : player.getName();
        setRank(player.getUniqueId(), name, normalizedRank);
    }

    public void setRank(UUID uuid, String name, String rankId) {
        String normalizedRank = RankUtil.normalize(rankId);
        rankCache.put(uuid, normalizedRank);
        nameCache.put(uuid, name);
        explicitRanks.add(uuid);

        storageManager.saveRank(uuid, name, normalizedRank).exceptionally(throwable -> {
            plugin.getLogger().warning("Could not save rank for " + name + ": " + throwable.getMessage());
            return null;
        });

        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            rememberName(online);
            plugin.getVisibilityManager().refreshPlayer(online);
        }
    }

    public void removeRank(OfflinePlayer player) {
        UUID uuid = player.getUniqueId();
        String name = player.getName() == null ? uuid.toString() : player.getName();
        rankCache.remove(uuid);
        explicitRanks.remove(uuid);
        nameCache.put(uuid, name);

        storageManager.deleteRank(uuid).exceptionally(throwable -> {
            plugin.getLogger().warning("Could not delete rank for " + name + ": " + throwable.getMessage());
            return null;
        });

        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            syncFromPermissions(online);
            plugin.getVisibilityManager().refreshPlayer(online);
        }
    }

    public void syncOnlinePlayersFromPermissions() {
        Bukkit.getOnlinePlayers().forEach(this::syncFromPermissions);
    }

    public void syncFromPermissions(Player player) {
        if (!plugin.getConfig().getBoolean("rank-sync.permission-sync.enabled", true)) {
            return;
        }
        UUID uuid = player.getUniqueId();
        boolean overrideStored = plugin.getConfig().getBoolean("rank-sync.permission-sync.override-stored-ranks", false);
        if (!overrideStored && explicitRanks.contains(uuid)) {
            return;
        }

        Optional<RankDefinition> permissionRank = plugin.getConfigManager().getRanksByPriorityDescending().stream()
                .filter(rank -> !rank.permission().isBlank())
                .filter(rank -> player.hasPermission(rank.permission()))
                .findFirst();

        if (permissionRank.isPresent()) {
            rankCache.put(uuid, permissionRank.get().id());
        } else if (overrideStored || !explicitRanks.contains(uuid)) {
            rankCache.remove(uuid);
        }
    }

    public void saveCachedRanks() {
        for (UUID uuid : explicitRanks) {
            String rankId = rankCache.get(uuid);
            if (rankId == null) {
                continue;
            }
            String name = nameCache.getOrDefault(uuid, uuid.toString());
            storageManager.saveRank(uuid, name, rankId).exceptionally(throwable -> {
                plugin.getLogger().warning("Could not auto-save rank for " + name + ": " + throwable.getMessage());
                return null;
            });
        }
    }

    public RankDefinition getRank(UUID uuid) {
        return plugin.getConfigManager().getRank(getRankId(uuid));
    }

    public String getRankId(UUID uuid) {
        return rankCache.getOrDefault(uuid, plugin.getConfigManager().getDefaultRankId());
    }

    public Map<UUID, RankAssignment> getCachedRanksSnapshot() {
        Map<UUID, RankAssignment> snapshot = new LinkedHashMap<>();
        for (Map.Entry<UUID, String> entry : rankCache.entrySet()) {
            UUID uuid = entry.getKey();
            snapshot.put(uuid, new RankAssignment(uuid, nameCache.getOrDefault(uuid, uuid.toString()), entry.getValue()));
        }
        return snapshot;
    }

    public void rememberName(Player player) {
        nameCache.put(player.getUniqueId(), player.getName());
    }

    public record RankAssignment(UUID uuid, String name, String rankId) {
    }
}
