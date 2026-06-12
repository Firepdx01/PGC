package firepdx.pgc.net.managers;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;

public final class VisibilityManager {
    private final PGCVisibility plugin;
    private BukkitTask pendingRefresh;

    public VisibilityManager(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void requestRefreshAll() {
        long delay = Math.max(1L, plugin.getConfig().getLong("settings.refresh.debounce-ticks", 1L));
        if (pendingRefresh != null) {
            pendingRefresh.cancel();
        }
        pendingRefresh = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pendingRefresh = null;
            refreshAll();
        }, delay);
    }

    public void refreshAll() {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, this::refreshAll);
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                applyPair(viewer, target);
            }
        }
    }

    public void refreshPlayer(Player player) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> refreshPlayer(player));
            return;
        }

        for (Player other : Bukkit.getOnlinePlayers()) {
            applyPair(player, other);
            applyPair(other, player);
        }
    }

    public void protectJoiningPlayer(Player player) {
        if (!plugin.getConfig().getBoolean("settings.join-protection", true)) {
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> protectJoiningPlayer(player));
            return;
        }

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.getUniqueId().equals(player.getUniqueId())) {
                continue;
            }
            other.hidePlayer(plugin, player);
            player.hidePlayer(plugin, other);
        }
    }

    public void releaseJoinProtection(Player player) {
        refreshPlayer(player);
    }

    public void applyPair(Player viewer, Player target) {
        if (viewer.getUniqueId().equals(target.getUniqueId())) {
            return;
        }

        if (canSee(viewer, target)) {
            viewer.showPlayer(plugin, target);
        } else {
            viewer.hidePlayer(plugin, target);
        }
    }

    public boolean canSee(Player viewer, Player target) {
        if (viewer.getUniqueId().equals(target.getUniqueId())) {
            return true;
        }
        if (hasBypass(viewer)) {
            return true;
        }
        if (isVanishHidden(target)) {
            return false;
        }
        if (isSpectatorHiddenFrom(viewer, target)) {
            return false;
        }

        RankDefinition viewerRank = plugin.getRankManager().getRank(viewer.getUniqueId());
        RankDefinition targetRank = plugin.getRankManager().getRank(target.getUniqueId());
        return plugin.getConfigManager().canRankSee(viewerRank.id(), targetRank.id());
    }

    public boolean hasBypass(Player player) {
        String visibilityPermission = plugin.getConfig().getString("settings.bypass.visibility-permission", "pgc.visibility.bypass");
        String adminPermission = plugin.getConfig().getString("settings.bypass.admin-permission", "pgc.admin");
        String staffPermission = plugin.getConfig().getString("settings.bypass.staff-permission", "pgc.staff");
        return hasPermission(player, visibilityPermission)
                || hasPermission(player, adminPermission)
                || hasPermission(player, staffPermission);
    }

    public void broadcastJoinMessage(Player player) {
        if (!plugin.getConfig().getBoolean("settings.hide-join-messages", true)) {
            return;
        }
        broadcastVisibilityMessage("join", player, true);
    }

    public void broadcastQuitMessage(Player player) {
        if (!plugin.getConfig().getBoolean("settings.hide-quit-messages", true)) {
            return;
        }
        broadcastVisibilityMessage("quit", player, false);
    }

    public String debugLine(Player viewer, Player target) {
        RankDefinition viewerRank = plugin.getRankManager().getRank(viewer.getUniqueId());
        RankDefinition targetRank = plugin.getRankManager().getRank(target.getUniqueId());
        boolean result = canSee(viewer, target);
        return MessageUtil.raw(plugin.getConfigManager(), "debug-line", Map.of(
                "viewer", viewer.getName(),
                "target", target.getName(),
                "result", MessageUtil.yesNo(result),
                "viewer_rank", viewerRank.displayName(),
                "target_rank", targetRank.displayName()
        ));
    }

    private void broadcastVisibilityMessage(String key, Player target, boolean includeTarget) {
        RankDefinition rank = plugin.getRankManager().getRank(target.getUniqueId());
        String message = MessageUtil.raw(plugin.getConfigManager(), key, Map.of(
                "player", target.getName(),
                "rank", rank.displayName()
        ));
        if (message.isBlank()) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!includeTarget && viewer.getUniqueId().equals(target.getUniqueId())) {
                continue;
            }
            if (canSee(viewer, target)) {
                viewer.sendMessage(message);
            }
        }
    }

    private boolean isVanishHidden(Player target) {
        if (!plugin.getConfig().getBoolean("settings.compatibility.vanish-metadata", true)) {
            return false;
        }
        if (!target.hasMetadata("vanished")) {
            return false;
        }
        for (MetadataValue value : target.getMetadata("vanished")) {
            if (value.asBoolean()) {
                return true;
            }
        }
        return false;
    }

    private boolean isSpectatorHiddenFrom(Player viewer, Player target) {
        if (!plugin.getConfig().getBoolean("settings.compatibility.spectator-mode", false)) {
            return false;
        }
        return target.getGameMode() == GameMode.SPECTATOR && !hasBypass(viewer) && !viewer.hasPermission("pgc.visibility.spectator");
    }

    private boolean hasPermission(Player player, String permission) {
        return permission != null && !permission.isBlank() && player.hasPermission(permission);
    }
}
