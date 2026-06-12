package firepdx.pgc.net.commands;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.managers.RankDefinition;
import firepdx.pgc.net.managers.RankManager;
import firepdx.pgc.net.utils.MessageUtil;
import firepdx.pgc.net.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class PGCCommand implements CommandExecutor, TabCompleter {
    private final PGCVisibility plugin;
    private final AddRankCommand addRankCommand;
    private final RemoveRankCommand removeRankCommand;
    private final ReloadCommand reloadCommand;

    public PGCCommand(PGCVisibility plugin) {
        this.plugin = plugin;
        this.addRankCommand = new AddRankCommand(plugin);
        this.removeRankCommand = new RemoveRankCommand(plugin);
        this.reloadCommand = new ReloadCommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            if (!has(sender, "pgc.use")) {
                MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                return true;
            }
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);
        switch (subCommand) {
            case "add" -> {
                if (!has(sender, "pgc.rank.add")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                addRankCommand.execute(sender, args);
            }
            case "remove" -> {
                if (!has(sender, "pgc.rank.remove")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                removeRankCommand.execute(sender, args);
            }
            case "reload" -> {
                if (!has(sender, "pgc.reload")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                reloadCommand.execute(sender);
            }
            case "info" -> {
                if (!has(sender, "pgc.use")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                sendInfo(sender);
            }
            case "list" -> {
                if (!has(sender, "pgc.list")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                sendList(sender, args);
            }
            case "gui" -> {
                if (!has(sender, "pgc.gui")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "player-required");
                    return true;
                }
                plugin.getMainGUI().open(player);
            }
            case "debug" -> {
                if (!has(sender, "pgc.debug")) {
                    MessageUtil.send(sender, plugin.getConfigManager(), "no-permission");
                    return true;
                }
                sendDebug(sender, args);
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return partial(args[0], List.of("add", "remove", "reload", "help", "info", "list", "gui", "debug"));
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("list"))) {
            List<String> suggestions = new ArrayList<>(plugin.getConfigManager().getRankIds());
            if (args[0].equalsIgnoreCase("remove")) {
                Bukkit.getOnlinePlayers().forEach(player -> suggestions.add(player.getName()));
            }
            return partial(args[1], suggestions);
        }

        if (args.length == 3 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("debug"))) {
            return partial(args[2], Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("debug")) {
            return partial(args[1], Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
        }

        return List.of();
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(MessageUtil.color("&8&m--------------------------------"));
        sender.sendMessage(MessageUtil.color("&bPGC Visibility &7commands"));
        sender.sendMessage(MessageUtil.color("&f/pgc add <rank> <player> &7- assign a visibility rank"));
        sender.sendMessage(MessageUtil.color("&f/pgc remove [rank] <player> &7- return a player to Member"));
        sender.sendMessage(MessageUtil.color("&f/pgc list [rank] &7- list cached rank assignments"));
        sender.sendMessage(MessageUtil.color("&f/pgc debug <viewer> <target> &7- explain a visibility result"));
        sender.sendMessage(MessageUtil.color("&f/pgc gui &7- open GUI management"));
        sender.sendMessage(MessageUtil.color("&f/pgc reload &7- reload config and storage"));
        sender.sendMessage(MessageUtil.color("&8&m--------------------------------"));
    }

    private void sendInfo(CommandSender sender) {
        sender.sendMessage(MessageUtil.color("&bPGC Visibility &7v" + plugin.getDescription().getVersion()));
        sender.sendMessage(MessageUtil.color("&7Storage: &f" + plugin.getStorageManager().type() + " &8(" + (plugin.isStorageReady() ? "ready" : "starting") + ")"));
        sender.sendMessage(MessageUtil.color("&7Default rank: &f" + plugin.getConfigManager().getDefaultRankId()));
        sender.sendMessage(MessageUtil.color("&7Online players: &f" + Bukkit.getOnlinePlayers().size()));
        sender.sendMessage(MessageUtil.color("&7Loaded ranks: &f" + plugin.getConfigManager().getRankIds()));
    }

    private void sendList(CommandSender sender, String[] args) {
        String filter = args.length >= 2 ? plugin.getConfigManager().findRank(args[1]).map(RankDefinition::id).orElse(null) : null;
        if (args.length >= 2 && filter == null) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-rank", Map.of("rank", args[1]));
            return;
        }

        Map<UUID, RankManager.RankAssignment> snapshot = plugin.getRankManager().getCachedRanksSnapshot();
        sender.sendMessage(MessageUtil.color("&bPGC cached ranks:"));
        int shown = 0;
        for (RankManager.RankAssignment assignment : snapshot.values()) {
            if (filter != null && !assignment.rankId().equals(filter)) {
                continue;
            }
            RankDefinition rank = plugin.getConfigManager().getRank(assignment.rankId());
            sender.sendMessage(MessageUtil.color("&7- &f" + assignment.name() + " &8-> &b" + rank.displayName()));
            shown++;
        }
        if (shown == 0) {
            sender.sendMessage(MessageUtil.color("&7No cached rank assignments found."));
        }
    }

    private void sendDebug(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(MessageUtil.color("&cUsage: /pgc debug <viewer> <target>"));
            return;
        }

        Optional<Player> viewer = PlayerUtil.resolveOnlinePlayer(args[1]);
        Optional<Player> target = PlayerUtil.resolveOnlinePlayer(args[2]);
        if (viewer.isEmpty()) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-player", Map.of("player", args[1]));
            return;
        }
        if (target.isEmpty()) {
            MessageUtil.send(sender, plugin.getConfigManager(), "unknown-player", Map.of("player", args[2]));
            return;
        }

        sender.sendMessage(plugin.getVisibilityManager().debugLine(viewer.get(), target.get()));
    }

    private boolean has(CommandSender sender, String permission) {
        return !(sender instanceof Player) || sender.hasPermission(permission) || sender.hasPermission("pgc.admin");
    }

    private List<String> partial(String input, List<String> options) {
        String normalized = input.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(normalized))
                .sorted()
                .toList();
    }
}
