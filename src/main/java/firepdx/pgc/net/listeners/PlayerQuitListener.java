package firepdx.pgc.net.listeners;

import firepdx.pgc.net.PGCVisibility;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerQuitListener implements Listener {
    private final PGCVisibility plugin;

    public PlayerQuitListener(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getRankManager().rememberName(event.getPlayer());

        if (plugin.getConfig().getBoolean("settings.hide-quit-messages", true)) {
            event.setQuitMessage(null);
            plugin.getVisibilityManager().broadcastQuitMessage(event.getPlayer());
        }
    }
}
