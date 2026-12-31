package com.eren.lobbymanager;

import com.eren.lobbymanager.command.LobbyCommand;
import com.eren.lobbymanager.command.LobbyManagerCommand;
import com.eren.lobbymanager.command.SpawnCommand;
import com.eren.lobbymanager.config.PluginSettings;
import com.eren.lobbymanager.listener.MenuListener;
import com.eren.lobbymanager.listener.PlayerConnectionListener;
import com.eren.lobbymanager.listener.PromptListener;
import com.eren.lobbymanager.service.LobbyService;
import com.eren.lobbymanager.service.MessageService;
import com.eren.lobbymanager.service.MetricsReporter;
import com.eren.lobbymanager.service.PromptService;
import com.eren.lobbymanager.storage.StorageProvider;
import com.eren.lobbymanager.storage.jdbc.DatabaseConfig;
import com.eren.lobbymanager.storage.jdbc.JdbcStorageProvider;
import com.eren.lobbymanager.util.BannerArt;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class LobbyManagerPlugin extends JavaPlugin {

    private PluginSettings settings;
    private MessageService messages;
    private StorageProvider storageProvider;
    private LobbyService lobbyService;
    private PromptService promptService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = new PluginSettings(this);
        messages = new MessageService(this, settings);
        promptService = new PromptService(this);
        BannerArt.print(this, '#');
        reloadPluginState();
        MetricsReporter.start(this, settings.metricsEnabled());
        registerCommands();
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new PromptListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(this), this);
    }

    @Override
    public void onDisable() {
        MetricsReporter.shutdown();
        SchedulerCompat.cancelTasks(this);
        if (promptService != null) {
            promptService.clearAll();
        }
        if (storageProvider != null) {
            storageProvider.close();
        }
    }

    public void reloadPluginState() {
        reloadConfig();
        if (settings == null) {
            settings = new PluginSettings(this);
        } else {
            settings.reload();
        }
        if (messages == null) {
            messages = new MessageService(this, settings);
        } else {
            messages.reload();
        }
        if (storageProvider != null) {
            storageProvider.close();
        }
        DatabaseConfig databaseConfig = DatabaseConfig.fromSettings(this, settings);
        storageProvider = new JdbcStorageProvider(databaseConfig, getLogger());
        storageProvider.initialize();
        if (lobbyService == null) {
            lobbyService = new LobbyService(this, storageProvider, settings);
        } else {
            lobbyService.reload(storageProvider, settings);
        }
        MetricsReporter.shutdown();
        MetricsReporter.start(this, settings.metricsEnabled());
    }

    private void registerCommands() {
        LobbyCommand lobbyCommand = new LobbyCommand(this);
        SpawnCommand spawnCommand = new SpawnCommand(this);
        LobbyManagerCommand lobbyManagerCommand = new LobbyManagerCommand(this);
        registerCommand("lobby", lobbyCommand);
        registerCommand("spawn", spawnCommand);
        registerCommand("lm", lobbyManagerCommand);
    }

    private void registerCommand(String name, Object executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Missing command registration for " + name);
        }
        if (executor instanceof org.bukkit.command.CommandExecutor commandExecutor) {
            command.setExecutor(commandExecutor);
        }
        if (executor instanceof org.bukkit.command.TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    public PluginSettings settings() {
        return settings;
    }

    public MessageService messages() {
        return messages;
    }

    public StorageProvider storage() {
        return storageProvider;
    }

    public LobbyService lobbyService() {
        return lobbyService;
    }

    public PromptService promptService() {
        return promptService;
    }
}
