package firepdx.pgc.net;

import firepdx.pgc.net.api.PGCVisibilityAPI;
import firepdx.pgc.net.commands.PGCCommand;
import firepdx.pgc.net.gui.MainGUI;
import firepdx.pgc.net.listeners.PlayerJoinListener;
import firepdx.pgc.net.listeners.PlayerQuitListener;
import firepdx.pgc.net.listeners.VisibilityListener;
import firepdx.pgc.net.managers.ConfigManager;
import firepdx.pgc.net.managers.RankManager;
import firepdx.pgc.net.managers.VisibilityManager;
import firepdx.pgc.net.storage.MySQLManager;
import firepdx.pgc.net.storage.SQLiteManager;
import firepdx.pgc.net.storage.StorageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.logging.Level;

public final class PGCVisibility extends JavaPlugin {
    private ConfigManager configManager;
    private StorageManager storageManager;
    private RankManager rankManager;
    private VisibilityManager visibilityManager;
    private MainGUI mainGUI;
    private BukkitTask autoSaveTask;
    private volatile boolean storageReady;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        configManager = new ConfigManager(this);
        configManager.reload();

        storageManager = createStorageManager();
        rankManager = new RankManager(this, storageManager);
        visibilityManager = new VisibilityManager(this);
        mainGUI = new MainGUI(this);

        PGCVisibilityAPI.setInstance(new PGCVisibilityAPI(this));

        registerCommands();
        registerListeners();
        initializeStorage();
        scheduleAutoSave();

        getLogger().info("PGC Visibility enabled.");
    }

    @Override
    public void onDisable() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
        }
        if (rankManager != null) {
            rankManager.saveCachedRanks();
        }
        if (storageManager != null) {
            storageManager.close();
        }
        PGCVisibilityAPI.setInstance(null);
        getLogger().info("PGC Visibility disabled.");
    }

    public void reloadPlugin() {
        reloadConfig();
        configManager.reload();

        StorageManager oldStorage = storageManager;
        storageManager = createStorageManager();
        rankManager.setStorageManager(storageManager);
        if (oldStorage != null) {
            oldStorage.close();
        }

        initializeStorage();
        scheduleAutoSave();
        rankManager.syncOnlinePlayersFromPermissions();
        visibilityManager.requestRefreshAll();
    }

    private void registerCommands() {
        PGCCommand pgcCommand = new PGCCommand(this);
        PluginCommand command = getCommand("pgc");
        if (command == null) {
            getLogger().severe("Command /pgc is missing from plugin.yml.");
            return;
        }
        command.setExecutor(pgcCommand);
        command.setTabCompleter(pgcCommand);
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        Bukkit.getPluginManager().registerEvents(new PlayerQuitListener(this), this);
        Bukkit.getPluginManager().registerEvents(new VisibilityListener(this), this);
        Bukkit.getPluginManager().registerEvents(mainGUI, this);
    }

    private void initializeStorage() {
        storageReady = false;
        StorageManager initializingStorage = storageManager;
        initializingStorage.initialize().whenComplete((ignored, throwable) -> {
            if (storageManager != initializingStorage) {
                return;
            }
            if (throwable != null) {
                getLogger().severe("Failed to initialize " + initializingStorage.type() + " storage: " + throwable.getMessage());
                getLogger().log(Level.SEVERE, "Storage initialization failed", throwable);
                return;
            }

            storageReady = true;
            rankManager.loadStoredRanks().whenComplete((loaded, loadError) -> {
                if (loadError != null) {
                    getLogger().warning("Could not preload stored ranks: " + loadError.getMessage());
                }
                Bukkit.getScheduler().runTask(this, () -> {
                    Bukkit.getOnlinePlayers().forEach(player -> rankManager.loadPlayer(player, false));
                    visibilityManager.requestRefreshAll();
                });
            });
        });
    }

    private StorageManager createStorageManager() {
        String type = getConfig().getString("storage.type", "sqlite").toLowerCase();
        if (type.equals("mysql")) {
            return new MySQLManager(this);
        }
        return new SQLiteManager(this);
    }

    private void scheduleAutoSave() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
            autoSaveTask = null;
        }
        if (!getConfig().getBoolean("settings.auto-save.enabled", true)) {
            return;
        }

        long seconds = Math.max(30L, getConfig().getLong("settings.auto-save.interval-seconds", 300L));
        autoSaveTask = Bukkit.getScheduler().runTaskTimerAsynchronously(this, rankManager::saveCachedRanks, seconds * 20L, seconds * 20L);
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public StorageManager getStorageManager() {
        return storageManager;
    }

    public RankManager getRankManager() {
        return rankManager;
    }

    public VisibilityManager getVisibilityManager() {
        return visibilityManager;
    }

    public MainGUI getMainGUI() {
        return mainGUI;
    }

    public boolean isStorageReady() {
        return storageReady;
    }
}
