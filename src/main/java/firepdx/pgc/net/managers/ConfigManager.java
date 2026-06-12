package firepdx.pgc.net.managers;

import firepdx.pgc.net.PGCVisibility;
import firepdx.pgc.net.utils.RankUtil;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ConfigManager {
    private final PGCVisibility plugin;
    private final Map<String, RankDefinition> ranks = new LinkedHashMap<>();
    private final Map<String, Set<String>> visibilityRules = new HashMap<>();
    private String defaultRankId = "member";

    public ConfigManager(PGCVisibility plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        ranks.clear();
        visibilityRules.clear();
        defaultRankId = RankUtil.normalize(plugin.getConfig().getString("settings.default-rank", "member"));
        loadRanks();
        loadVisibilityRules();
    }

    private void loadRanks() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("ranks");
        if (section == null) {
            ranks.put("member", new RankDefinition("member", "Member", 0, true, false, "", List.of()));
            return;
        }

        for (String key : section.getKeys(false)) {
            String id = RankUtil.normalize(key);
            String path = "ranks." + key + ".";
            String displayName = plugin.getConfig().getString(path + "display-name", key);
            int priority = plugin.getConfig().getInt(path + "priority", 0);
            boolean member = plugin.getConfig().getBoolean(path + "member", id.equals(defaultRankId));
            boolean seesAll = plugin.getConfig().getBoolean(path + "sees-all", false);
            String permission = plugin.getConfig().getString(path + "permission", "");
            List<String> aliases = plugin.getConfig().getStringList(path + "aliases").stream()
                    .map(RankUtil::normalize)
                    .filter(alias -> !alias.isBlank())
                    .distinct()
                    .toList();

            ranks.put(id, new RankDefinition(id, displayName, priority, member, seesAll, permission, aliases));
        }

        if (!ranks.containsKey(defaultRankId)) {
            plugin.getLogger().warning("Default rank '" + defaultRankId + "' is missing. Falling back to member.");
            defaultRankId = "member";
        }
        ranks.putIfAbsent("member", new RankDefinition("member", "Member", 0, true, false, "", List.of()));
    }

    private void loadVisibilityRules() {
        for (RankDefinition rank : ranks.values()) {
            List<String> configured = plugin.getConfig().getStringList("visibility-rules." + rank.id());
            Set<String> allowed = new LinkedHashSet<>();

            if (configured.isEmpty()) {
                if (rank.seesAll()) {
                    allowed.add("*");
                } else {
                    allowed.add(defaultRankId);
                }
            } else {
                configured.stream()
                        .map(value -> value.equals("*") ? "*" : RankUtil.normalize(value))
                        .filter(value -> value.equals("*") || ranks.containsKey(value))
                        .forEach(allowed::add);
            }

            visibilityRules.put(rank.id(), allowed);
        }
    }

    public boolean canRankSee(String viewerRankId, String targetRankId) {
        String viewer = RankUtil.normalize(viewerRankId);
        String target = RankUtil.normalize(targetRankId);
        Set<String> allowed = visibilityRules.getOrDefault(viewer, Set.of(defaultRankId));
        return allowed.contains("*") || allowed.contains(target);
    }

    public Optional<RankDefinition> findRank(String input) {
        String normalized = RankUtil.normalize(input);
        RankDefinition direct = ranks.get(normalized);
        if (direct != null) {
            return Optional.of(direct);
        }
        return ranks.values().stream()
                .filter(rank -> rank.aliases().contains(normalized))
                .findFirst();
    }

    public RankDefinition getRank(String id) {
        return ranks.getOrDefault(RankUtil.normalize(id), ranks.get(defaultRankId));
    }

    public String getDefaultRankId() {
        return defaultRankId;
    }

    public Collection<RankDefinition> getRanks() {
        return Collections.unmodifiableCollection(ranks.values());
    }

    public List<RankDefinition> getRanksByPriorityDescending() {
        List<RankDefinition> sorted = new ArrayList<>(ranks.values());
        sorted.sort(Comparator.comparingInt(RankDefinition::priority).reversed());
        return sorted;
    }

    public List<String> getRankIds() {
        return new ArrayList<>(ranks.keySet());
    }

    public String getMessage(String key) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, key);
        return message.toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT)) ? message : prefix + message;
    }

    public String getRawMessage(String key) {
        return plugin.getConfig().getString("messages." + key, "");
    }
}
