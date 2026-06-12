package firepdx.pgc.net.utils;

import firepdx.pgc.net.managers.ConfigManager;
import firepdx.pgc.net.managers.RankDefinition;

import java.util.Optional;

public final class RankUtil {
    private RankUtil() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        return input.trim().toLowerCase().replaceAll("[^a-z0-9_-]", "");
    }

    public static Optional<RankDefinition> matchRank(ConfigManager configManager, String input) {
        return configManager.findRank(input);
    }
}
