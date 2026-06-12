package firepdx.pgc.net.storage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface StorageManager {
    CompletableFuture<Void> initialize();

    CompletableFuture<Optional<StoredRank>> loadRank(UUID uuid);

    CompletableFuture<List<StoredRank>> listRanks();

    CompletableFuture<Void> saveRank(UUID uuid, String name, String rankId);

    CompletableFuture<Void> deleteRank(UUID uuid);

    void close();

    String type();

    record StoredRank(UUID uuid, String name, String rankId, long updatedAt) {
    }
}
