package io.github.whyshallow.nickcore;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

public final class NickCore extends JavaPlugin {
    private static final Map<String, PermissionDefault> DEFAULT_VALUES = Map.of(
            "op", PermissionDefault.OP,
            "not op", PermissionDefault.NOT_OP,
            "true", PermissionDefault.TRUE,
            "false", PermissionDefault.FALSE
    );
    private static final Set<String> PERMISSIONS = Set.of(
            "nickcore.use",
            "nickcore.set",
            "nickcore.reset",
            "nickcore.reload",
            "nickcore.bypass",
            "nickcore.color"
    );

    private NickStorage storage;
    private NickManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        NickValidator validator;
        try {
            validator = new NickValidator(getConfig());
        } catch (IllegalArgumentException exception) {
            getLogger().severe("Invalid NickCore configuration: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        applyPermissionDefaults();
        String databaseFile = getConfig().getString("database.file", "nickcore.db");
        if (databaseFile == null || databaseFile.isBlank()) {
            getLogger().severe("database.file must not be empty.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        storage = new NickStorage(this, Path.of(getDataFolder().getPath(), databaseFile));
        MessageManager messages = new MessageManager(this);
        manager = new NickManager(this, storage, messages, validator);

        getServer().getPluginManager().registerEvents(new NickListener(manager), this);
        getCommand("nick").setExecutor(new NickCommand(this, manager, messages));
        getCommand("nick").setTabCompleter(new NickTabCompleter(this, storage));

        storageReadyFailureHandler();
    }

    @Override
    public void onDisable() {
        if (storage != null) {
            storage.closeAsync().whenComplete((ignored, error) -> {
                if (error != null) {
                    getLogger().severe("Could not close the nickname database: " + error.getMessage());
                }
            });
        }
    }

    void applyPermissionDefaults() {
        for (String name : PERMISSIONS) {
            String configured = getConfig().getString("permission-defaults." + name, "op");
            PermissionDefault permissionDefault = configured == null
                    ? PermissionDefault.OP
                    : DEFAULT_VALUES.get(configured.toLowerCase(Locale.ROOT));
            if (permissionDefault == null) {
                getLogger().warning("Invalid default for " + name + "; using op.");
                permissionDefault = PermissionDefault.OP;
            }
            Permission permission = Bukkit.getPluginManager().getPermission(name);
            if (permission != null) {
                permission.setDefault(permissionDefault);
            }
        }
    }

    private void storageReadyFailureHandler() {
        storage.initialized().whenComplete((ignored, error) -> {
            if (error != null) {
                getLogger().severe("Could not initialize the nickname database: " + error.getMessage());
                Bukkit.getScheduler().runTask(this, () -> getServer().getPluginManager().disablePlugin(this));
            }
        });
    }
}
