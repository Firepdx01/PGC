package firepdx.pgc.net.commands;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import firepdx.pgc.net.utils.MessageUtil;
import firepdx.pgc.net.utils.PlayerUtil;
import firepdx.pgc.net.utils.RankUtil;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.Map;
import java.util.Optional;

public final class RemoveRankCommand {
    private final PGCVisibility plugin;

    public RemoveRankCommand(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.color("&cUsage: /pgc remove [rank] <player>"));
            return;
        }

        String playerInput;
        Optional<RankDefinition> expectedRank = Optional.empty();
        if (args.length >= 3) {
            expectedRank = RankUtil.matchRank(plugin.getConfigManager(), args[1]);
            if (expectedRank.isEmpty()) {
                MessageUtil.send(sender, plugin.getConfigManager(), "unknown-rank", Map.of("rank", args[1]));
                return;
            }
            playerInput = args[2];
        } else {
            playerInput = args[1];
        }

        Optional<OfflinePlayer> target = PlayerUtil.resolveOfflinePlayer(playerInput);
        if (target.isEmpty()) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-player", Map.of("player", playerInput));
            return;
        }

        OfflinePlayer player = target.get();
        String currentRank = plugin.getRankManager().getRankId(player.getUniqueId());
        if (expectedRank.isPresent() && !expectedRank.get().id().equals(currentRank)) {
            sender.sendMessage(MessageUtil.color("&c" + (player.getName() == null ? player.getUniqueId() : player.getName())
                    + " is currently " + plugin.getConfigManager().getRank(currentRank).displayName() + ", not "
                    + expectedRank.get().displayName() + "."));
            return;
        }

        plugin.getRankManager().removeRank(player);
        MessageUtil.send(sender, plugin.getConfigManager(), "rank-removed", Map.of(
                "player", player.getName() == null ? player.getUniqueId().toString() : player.getName()
        ));
    }
}
