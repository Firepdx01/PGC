package firepdx.pgc.net.utils;

import firepdx.pgc.net.managers.ConfigManager;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Map;

public final class MessageUtil {
    private MessageUtil() {
    }

    public static void send(CommandSender sender, ConfigManager configManager, String key) {
        sender.sendMessage(color(configManager.getMessage(key)));
    }

    public static void send(CommandSender sender, ConfigManager configManager, String key, Map<String, String> placeholders) {
        sender.sendMessage(color(format(configManager.getMessage(key), placeholders)));
    }

    public static String raw(ConfigManager configManager, String key, Map<String, String> placeholders) {
        return color(format(configManager.getRawMessage(key), placeholders));
    }

    public static String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }

    public static String format(String input, Map<String, String> placeholders) {
        String formatted = input == null ? "" : input;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            formatted = formatted.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return formatted;
    }

    public static String yesNo(boolean value) {
        return value ? color("&aALLOW") : color("&cHIDE");
    }
}
