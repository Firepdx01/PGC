package firepdx.pgc.net.listeners;

import firepdx.pgc.net.PGCVisibility;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.server.PluginEnableEvent;

public final class VisibilityListener implements Listener {
    private final PGCVisibility plugin;

    public VisibilityListener(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (plugin.getConfig().getBoolean("settings.refresh.world-support", true)) {
            refreshNextTick();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (plugin.getConfig().getBoolean("settings.refresh.teleport-protection", true)) {
            refreshNextTick();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        refreshNextTick();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        refreshNextTick();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginEnable(PluginEnableEvent event) {
        String name = event.getPlugin().getName();
        if (name.equalsIgnoreCase("TAB")
                || name.equalsIgnoreCase("PlaceholderAPI")
                || name.equalsIgnoreCase("DeluxeChat")
                || name.equalsIgnoreCase("LuckPerms")) {
            refreshNextTick();
        }
    }

    private void refreshNextTick() {
        Bukkit.getScheduler().runTask(plugin, () -> plugin.getVisibilityManager().requestRefreshAll());
    }
}
