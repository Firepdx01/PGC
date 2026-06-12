package firepdx.pgc.net.commands;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import firepdx.pgc.net.utils.MessageUtil;
import firepdx.pgc.net.utils.PlayerUtil;
import firepdx.pgc.net.utils.RankUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;

public final class AddRankCommand {
    private final PGCVisibility plugin;

    public AddRankCommand(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void execute(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(MessageUtil.color("&cUsage: /pgc add <rank> <player>"));
            return;
        }

        Optional<RankDefinition> rank = RankUtil.matchRank(plugin.getConfigManager(), args[1]);
        if (rank.isEmpty()) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-rank", Map.of("rank", args[1]));
            return;
        }

        Optional<OfflinePlayer> target = PlayerUtil.resolveOfflinePlayer(args[2]);
        if (target.isEmpty()) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-player", Map.of("player", args[2]));
            return;
        }

        OfflinePlayer player = target.get();
        plugin.getRankManager().setRank(player, rank.get().id());
        MessageUtil.send(sender, plugin.getConfigManager(), "rank-added", Map.of(
                "player", player.getName() == null ? player.getUniqueId().toString() : player.getName(),
                "rank", rank.get().displayName()
        ));
        sendCreatorAlert(player, rank.get());
    }

    private void sendCreatorAlert(OfflinePlayer target, RankDefinition rank) {
        if (!plugin.getConfig().getBoolean("settings.creator-alerts", true)) {
            return;
        }
        boolean creatorRank = rank.id().equals("youtuber") || rank.aliases().contains("creator");
        if (!creatorRank) {
            return;
        }

        String playerName = target.getName() == null ? target.getUniqueId().toString() : target.getName();
        String message = MessageUtil.raw(plugin.getConfigManager(), "creator-alert", Map.of(
                "player", playerName,
                "rank", rank.displayName()
        ));
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("pgc.alerts.creator") || online.hasPermission("pgc.admin")) {
                online.sendMessage(message);
            }
        }
        plugin.getLogger().info(ChatColor.stripColor(message));
    }
}
