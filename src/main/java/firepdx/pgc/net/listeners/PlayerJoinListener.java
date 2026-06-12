package firepdx.pgc.net.listeners;

import firepdx.pgc.net.PGCVisibility;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerJoinListener implements Listener {
    private final PGCVisibility plugin;

    public PlayerJoinListener(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (plugin.getConfig().getBoolean("settings.hide-join-messages", true)) {
            event.setJoinMessage(null);
        }

        plugin.getRankManager().rememberName(event.getPlayer());
        plugin.getVisibilityManager().protectJoiningPlayer(event.getPlayer());
        plugin.getRankManager().loadPlayer(event.getPlayer(), true);
    }
}
