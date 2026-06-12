package firepdx.pgc.net.api;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public final class PGCVisibilityAPI {
    private static PGCVisibilityAPI instance;
    private final PGCVisibility plugin;

    public PGCVisibilityAPI(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public static Optional<PGCVisibilityAPI> get() {
        return Optional.ofNullable(instance);
    }

    public static void setInstance(PGCVisibilityAPI api) {
        instance = api;
    }

    public RankDefinition getRank(UUID uuid) {
        return plugin.getRankManager().getRank(uuid);
    }

    public String getRankId(UUID uuid) {
        return plugin.getRankManager().getRankId(uuid);
    }

    public void setRank(OfflinePlayer player, String rankId) {
        plugin.getRankManager().setRank(player, rankId);
    }

    public void setRank(UUID uuid, String name, String rankId) {
        plugin.getRankManager().setRank(uuid, name, rankId);
    }

    public void removeRank(OfflinePlayer player) {
        plugin.getRankManager().removeRank(player);
    }

    public boolean canSee(Player viewer, Player target) {
        return plugin.getVisibilityManager().canSee(viewer, target);
    }

    public void refreshAll() {
        plugin.getVisibilityManager().requestRefreshAll();
    }

    public void refreshPlayer(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            plugin.getVisibilityManager().refreshPlayer(player);
        }
    }
}
