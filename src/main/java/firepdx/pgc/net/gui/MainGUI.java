package firepdx.pgc.net.gui;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class MainGUI implements Listener {
    private final PGCVisibility plugin;
    private final RankGUI rankGUI;
    private final VisibilityGUI visibilityGUI;

    public MainGUI(PGCVisibility plugin) {
        this.plugin = plugin;
        this.rankGUI = new RankGUI(plugin);
        this.visibilityGUI = new VisibilityGUI(plugin);
    }

    public void open(Player player) {
        PGCGuiHolder holder = new PGCGuiHolder(PGCGuiHolder.Type.MAIN);
        Inventory inventory = Bukkit.createInventory(holder, 27, MessageUtil.color(plugin.getConfigManager().getRawMessage("gui-title")));
        holder.setInventory(inventory);

        inventory.setItem(11, item(Material.EMERALD, "&aRank Manager", List.of("&7View configured ranks", "&7and online rank counts.")));
        inventory.setItem(13, item(Material.ENDER_EYE, "&bVisibility Manager", List.of("&7View online players", "&7and their current rank.")));
        inventory.setItem(15, item(Material.REDSTONE, "&cRefresh Visibility", List.of("&7Force a full hide/show refresh.")));

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getView().getTopInventory().getHolder() instanceof PGCGuiHolder holder)) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        if (holder.type() == PGCGuiHolder.Type.MAIN) {
            handleMainClick(player, event.getSlot());
        } else if (holder.type() == PGCGuiHolder.Type.VISIBILITY) {
            plugin.getVisibilityManager().requestRefreshAll();
            player.sendMessage(MessageUtil.color("&aVisibility refreshed."));
        }
    }

    private void handleMainClick(Player player, int slot) {
        if (slot == 11) {
            rankGUI.open(player);
        } else if (slot == 13) {
            visibilityGUI.open(player);
        } else if (slot == 15) {
            plugin.getVisibilityManager().requestRefreshAll();
            player.sendMessage(MessageUtil.color("&aVisibility refreshed."));
        }
    }

    static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(MessageUtil.color(name));
            meta.setLore(lore.stream().map(MessageUtil::color).toList());
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }
}
