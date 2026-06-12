package firepdx.pgc.net.gui;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import firepdx.pgc.net.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class RankGUI {
    private final PGCVisibility plugin;

    public RankGUI(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        int size = Math.min(54, Math.max(9, ((plugin.getConfigManager().getRanks().size() + 8) / 9) * 9));
        PGCGuiHolder holder = new PGCGuiHolder(PGCGuiHolder.Type.RANKS);
        Inventory inventory = Bukkit.createInventory(holder, size, MessageUtil.color(plugin.getConfigManager().getRawMessage("rank-gui-title")));
        holder.setInventory(inventory);

        int slot = 0;
        for (RankDefinition rank : plugin.getConfigManager().getRanksByPriorityDescending()) {
            long onlineCount = Bukkit.getOnlinePlayers().stream()
                    .filter(online -> plugin.getRankManager().getRankId(online.getUniqueId()).equals(rank.id()))
                    .count();
            inventory.setItem(slot++, MainGUI.item(material(rank), "&b" + rank.displayName(), List.of(
                    "&7ID: &f" + rank.id(),
                    "&7Priority: &f" + rank.priority(),
                    "&7Can see: &f" + (rank.seesAll() ? "Everyone" : "Configured rules"),
                    "&7Online: &f" + onlineCount
            )));
        }

        player.openInventory(inventory);
    }

    private Material material(RankDefinition rank) {
        return switch (rank.id()) {
            case "admin" -> Material.NETHER_STAR;
            case "staff", "team" -> Material.DIAMOND;
            case "mvp" -> Material.EMERALD;
            case "vip" -> Material.GOLD_INGOT;
            case "youtuber" -> Material.REDSTONE;
            default -> Material.PAPER;
        };
    }
}
