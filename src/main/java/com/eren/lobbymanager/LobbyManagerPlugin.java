package com.eren.lobbymanager;

import com.eren.lobbymanager.command.LobbyCommand;
import com.eren.lobbymanager.command.LobbyManagerCommand;
import com.eren.lobbymanager.command.SpawnCommand;
import com.eren.lobbymanager.config.PluginSettings;
import com.eren.lobbymanager.listener.MenuListener;
import com.eren.lobbymanager.listener.PlayerConnectionListener;
import com.eren.lobbymanager.listener.PromptListener;
import com.eren.lobbymanager.listener.SelectorItemListener;
import com.eren.lobbymanager.service.LobbyService;
import com.eren.lobbymanager.service.MessageService;
import com.eren.lobbymanager.service.MetricsReporter;
import com.eren.lobbymanager.service.PromptService;
import com.eren.lobbymanager.service.SelectorItemService;
import com.eren.lobbymanager.service.TeleportService;
import com.eren.lobbymanager.storage.StorageProvider;
import com.eren.lobbymanager.storage.jdbc.DatabaseConfig;
import com.eren.lobbymanager.storage.jdbc.JdbcStorageProvider;
import com.eren.lobbymanager.util.BannerArt;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.plugin.java.JavaPlugin;

public final class LobbyManagerPlugin extends JavaPlugin {

    private PluginSettings settings;
    private MessageService messages;
    private StorageProvider storageProvider;
    private LobbyService lobbyService;
    private PromptService promptService;
    private TeleportService teleportService;
    private SelectorItemService selectorItemService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.settings = new PluginSettings(this);
        this.messages = new MessageService(this, settings);
        this.storageProvider = new JdbcStorageProvider(DatabaseConfig.fromSettings(this, settings), getLogger());
        this.storageProvider.initialize();
        this.lobbyService = new LobbyService(this, storageProvider, settings);
        this.promptService = new PromptService(this);
        this.teleportService = new TeleportService(this);
        this.selectorItemService = new SelectorItemService(this);

        LobbyManagerCommand adminCommand = new LobbyManagerCommand(this);
        getCommand("lobbymanager").setExecutor(adminCommand);
        getCommand("lobbymanager").setTabCompleter(adminCommand);

        SpawnCommand spawnCommand = new SpawnCommand(this);
        getCommand("spawn").setExecutor(spawnCommand);
        getCommand("spawn").setTabCompleter(spawnCommand);

        LobbyCommand lobbyCommand = new LobbyCommand(this);
        getCommand("lobby").setExecutor(lobbyCommand);
        getCommand("lobby").setTabCompleter(lobbyCommand);

        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(this), this);
        getServer().getPluginManager().registerEvents(new PromptListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new SelectorItemListener(this), this);

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                new com.eren.lobbymanager.hook.LobbyPlaceholderExpansion(this).register();
            } catch (Throwable ignored) {
            }
        }

        BannerArt.print(this, '█');

        MetricsReporter.start(this, settings.metricsEnabled());
    }

    @Override
    public void onDisable() {
        if (teleportService != null) {
            teleportService.clearAll();
        }
        if (promptService != null) {
            promptService.clearAll();
        }
        SchedulerCompat.cancelTasks(this);
        MetricsReporter.shutdown();
        if (storageProvider != null) {
            storageProvider.close();
        }
    }

    public void reloadPluginState() {
        reloadConfig();
        settings.reload();
        lobbyService.reload(storageProvider, settings);
    }

    public PluginSettings settings() {
        return settings;
    }

    public MessageService messages() {
        return messages;
    }

    public LobbyService lobbyService() {
        return lobbyService;
    }

    public PromptService promptService() {
        return promptService;
    }

    public TeleportService teleportService() {
        return teleportService;
    }

    public SelectorItemService selectorItemService() {
        return selectorItemService;
    }
}
