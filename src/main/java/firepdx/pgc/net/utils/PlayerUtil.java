package firepdx.pgc.net.utils;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public final class PlayerUtil {
    private PlayerUtil() {
    }

    @SuppressWarnings("deprecation")
    public static Optional<OfflinePlayer> resolveOfflinePlayer(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }

        try {
            UUID uuid = UUID.fromString(input);
            return Optional.of(Bukkit.getOfflinePlayer(uuid));
        } catch (IllegalArgumentException ignored) {
            Player online = Bukkit.getPlayerExact(input);
            if (online != null) {
                return Optional.of(online);
            }
            return Optional.of(Bukkit.getOfflinePlayer(input));
        }
    }

    public static Optional<Player> resolveOnlinePlayer(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(Bukkit.getPlayerExact(input));
    }
}
