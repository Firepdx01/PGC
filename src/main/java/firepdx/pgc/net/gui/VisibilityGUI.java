package firepdx.pgc.net.gui;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import firepdx.pgc.net.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class VisibilityGUI {
    private final PGCVisibility plugin;

    public VisibilityGUI(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        int online = Math.max(1, Bukkit.getOnlinePlayers().size());
        int size = Math.min(54, Math.max(9, ((online + 8) / 9) * 9));
        PGCGuiHolder holder = new PGCGuiHolder(PGCGuiHolder.Type.VISIBILITY);
        Inventory inventory = Bukkit.createInventory(holder, size, MessageUtil.color(plugin.getConfigManager().getRawMessage("visibility-gui-title")));
        holder.setInventory(inventory);

        int slot = 0;
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (slot >= inventory.getSize()) {
                break;
            }
            RankDefinition rank = plugin.getRankManager().getRank(onlinePlayer.getUniqueId());
            boolean canViewerSee = plugin.getVisibilityManager().canSee(player, onlinePlayer);
            inventory.setItem(slot++, MainGUI.item(Material.PLAYER_HEAD, "&f" + onlinePlayer.getName(), List.of(
                    "&7Rank: &b" + rank.displayName(),
                    "&7You see this player: " + (canViewerSee ? "&aYes" : "&cNo"),
                    "&7Click anywhere here to refresh."
            )));
        }

        player.openInventory(inventory);
    }
}
