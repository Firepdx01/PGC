package firepdx.pgc.net.commands;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.utils.MessageUtil;
import org.bukkit.command.CommandSender;

public final class ReloadCommand {
    private final PGCVisibility plugin;

    public ReloadCommand(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void execute(CommandSender sender) {
        plugin.reloadPlugin();
        MessageUtil.send(sender, plugin.getConfigManager(), "reloaded");
    }
}
