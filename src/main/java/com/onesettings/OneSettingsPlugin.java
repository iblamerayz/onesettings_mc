package com.onesettings;

import com.onesettings.command.MsgCommand;
import com.onesettings.command.ReplyCommand;
import com.onesettings.command.SettingsCommand;
import com.onesettings.command.TpAcceptCommand;
import com.onesettings.command.TpDenyCommand;
import com.onesettings.command.TpaCommand;
import com.onesettings.config.MessagesConfig;
import com.onesettings.config.PluginConfig;
import com.onesettings.gui.MenuListener;
import com.onesettings.listener.PlayerLifecycleListener;
import com.onesettings.listener.PublicChatListener;
import com.onesettings.service.PreferenceService;
import com.onesettings.service.PrivateMessageService;
import com.onesettings.service.TeleportRequestService;
import com.onesettings.service.VisibilityService;
import com.onesettings.storage.PreferenceStorage;
import com.onesettings.storage.YamlPreferenceStorage;
import com.onesettings.visual.VisualEffects;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.UUID;

/**
 * Main plugin bootstrap for OneSettings.
 */
public final class OneSettingsPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;
    private MessagesConfig messagesConfig;
    private VisualEffects visualEffects;
    private PreferenceStorage preferenceStorage;
    private PreferenceService preferenceService;
    private VisibilityService visibilityService;
    private PrivateMessageService privateMessageService;
    private TeleportRequestService teleportRequestService;

    @Override
    public void onEnable() {
        this.pluginConfig = new PluginConfig(this);
        this.messagesConfig = new MessagesConfig(this);
        this.visualEffects = new VisualEffects();

        this.preferenceStorage = new YamlPreferenceStorage(this);
        this.preferenceService = new PreferenceService(preferenceStorage, pluginConfig, getLogger());
        this.visibilityService = new VisibilityService(this, preferenceService);
        this.privateMessageService = new PrivateMessageService(preferenceService, messagesConfig, visualEffects);
        this.teleportRequestService = new TeleportRequestService(
                this, preferenceService, pluginConfig, messagesConfig, visualEffects
        );

        for (Player online : getServer().getOnlinePlayers()) {
            UUID playerId = online.getUniqueId();
            preferenceService.loadPlayer(playerId).thenAccept(ignored -> {
                if (!isEnabled()) {
                    return;
                }
                getServer().getScheduler().runTask(this, () -> {
                    if (!isEnabled()) {
                        return;
                    }
                    Player current = getServer().getPlayer(playerId);
                    if (current != null && current.isOnline()) {
                        visibilityService.applyOnJoin(current);
                    }
                });
            });
        }

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerLifecycleListener(
                this, preferenceService, visibilityService, privateMessageService, teleportRequestService
        ), this);
        pm.registerEvents(new PublicChatListener(preferenceService), this);
        pm.registerEvents(new MenuListener(), this);

        registerCommand("settings", new SettingsCommand(this));
        registerCommand("msg", new MsgCommand(this));
        registerCommand("reply", new ReplyCommand(this));
        registerCommand("tpa", new TpaCommand(this));
        registerCommand("tpaccept", new TpAcceptCommand(this));
        registerCommand("tpdeny", new TpDenyCommand(this));

        if (pluginConfig.debug()) {
            getLogger().info("OneSettings enabled in debug mode.");
        }
    }

    @Override
    public void onDisable() {
        if (preferenceService != null) {
            preferenceService.shutdown();
        } else if (preferenceStorage != null) {
            preferenceStorage.flushAndClose();
        }
    }

    /**
     * Reloads {@code config.yml} and {@code messages.yml}.
     */
    public void reloadAll() {
        if (pluginConfig != null) {
            pluginConfig.reload();
        }
        if (messagesConfig != null) {
            messagesConfig.reload();
        }
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public MessagesConfig getMessagesConfig() {
        return messagesConfig;
    }

    public PreferenceService getPreferenceService() {
        return preferenceService;
    }

    public VisibilityService getVisibilityService() {
        return visibilityService;
    }

    public PrivateMessageService getPrivateMessageService() {
        return privateMessageService;
    }

    public TeleportRequestService getTeleportRequestService() {
        return teleportRequestService;
    }

    public VisualEffects getVisualEffects() {
        return visualEffects;
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '" + name + "' is missing from plugin.yml.");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }
}
