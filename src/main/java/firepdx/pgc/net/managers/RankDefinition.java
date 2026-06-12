package firepdx.pgc.net.managers;

import java.util.List;

public record RankDefinition(
        String id,
        String displayName,
        int priority,
        boolean member,
        boolean seesAll,
        String permission,
        List<String> aliases
) {
}
