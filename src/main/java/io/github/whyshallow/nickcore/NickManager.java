package io.github.whyshallow.nickcore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class NickManager {
    private final NickCore plugin;
    private final NickStorage storage;
    private final MessageManager messages;
    private volatile NickValidator validator;

    NickManager(NickCore plugin, NickStorage storage, MessageManager messages, NickValidator validator) {
        this.plugin = plugin;
        this.storage = storage;
        this.messages = messages;
        this.validator = validator;
    }

    void reloadValidator(NickValidator newValidator) {
        validator = newValidator;
    }

    void setNickname(CommandSender sender, String targetName, String rawNickname) {
        NickValidator currentValidator = validator;
        NickValidator.Result result = currentValidator.validate(
                rawNickname,
                sender.hasPermission("nickcore.bypass"),
                sender.hasPermission("nickcore.color")
        );
        if (result.status() != NickValidator.Status.VALID) {
            sendValidationError(sender, result.status(), currentValidator);
            return;
        }

        Player online = findOnlinePlayer(targetName);
        if (online != null) {
            persistNickname(sender, online.getUniqueId(), online.getName(), result.nickname());
            return;
        }
        if (!plugin.getConfig().getBoolean("offline-player-support", true)) {
            messages.send(sender, "offline-disabled");
            return;
        }

        storage.findPlayer(targetName).whenComplete((record, error) -> runOnServerThread(() -> {
            if (error != null) {
                reportDatabaseFailure(sender, error);
            } else if (record.isEmpty()) {
                messages.send(sender, "player-not-found");
            } else {
                NickStorage.PlayerRecord player = record.get();
                persistNickname(sender, player.uuid(), player.username(), result.nickname());
            }
        }));
    }

    void resetNickname(CommandSender sender, String targetName) {
        Player online = findOnlinePlayer(targetName);
        if (online != null) {
            persistReset(sender, online.getUniqueId(), online.getName());
            return;
        }
        if (!plugin.getConfig().getBoolean("offline-player-support", true)) {
            messages.send(sender, "offline-disabled");
            return;
        }

        storage.findPlayer(targetName).whenComplete((record, error) -> runOnServerThread(() -> {
            if (error != null) {
                reportDatabaseFailure(sender, error);
            } else if (record.isEmpty()) {
                messages.send(sender, "player-not-found");
            } else {
                NickStorage.PlayerRecord player = record.get();
                persistReset(sender, player.uuid(), player.username());
            }
        }));
    }

    void applySavedNickname(Player player) {
        storage.recordJoin(player.getUniqueId(), player.getName()).whenComplete((nickname, error) ->
                runOnServerThread(() -> {
                    if (error != null) {
                        reportDatabaseFailure(null, error);
                    } else if (nickname.isPresent()) {
                        Player current = Bukkit.getPlayer(player.getUniqueId());
                        if (current != null) {
                            apply(current, nickname.get());
                        }
                    }
                })
        );
    }

    private void persistNickname(CommandSender sender, UUID uuid, String username, String nickname) {
        storage.setNickname(uuid, username, nickname).whenComplete((ignored, error) -> runOnServerThread(() -> {
            if (error != null) {
                reportDatabaseFailure(sender, error);
                return;
            }
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                apply(online, nickname);
            }
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", username);
            placeholders.put("nickname", nickname);
            messages.send(sender, "changed", placeholders);
        }));
    }

    private void persistReset(CommandSender sender, UUID uuid, String username) {
        storage.resetNickname(uuid).whenComplete((ignored, error) -> runOnServerThread(() -> {
            if (error != null) {
                reportDatabaseFailure(sender, error);
                return;
            }
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                apply(online, username);
            }
            messages.send(sender, "reset", Map.of("player", username));
        }));
    }

    private void apply(Player player, String nickname) {
        Component component = messages.nicknameComponent(nickname);
        player.displayName(component);
        player.playerListName(component);
    }

    private void sendValidationError(
            CommandSender sender,
            NickValidator.Status status,
            NickValidator currentValidator
    ) {
        switch (status) {
            case EMPTY -> messages.send(sender, "invalid-nickname");
            case TOO_SHORT -> messages.send(sender, "nickname-too-short",
                    Map.of("minimum", Integer.toString(currentValidator.minimumLength())));
            case TOO_LONG -> messages.send(sender, "nickname-too-long",
                    Map.of("maximum", Integer.toString(currentValidator.maximumLength())));
            case COLOR_PERMISSION_REQUIRED -> messages.send(sender, "color-permission");
            case INVALID -> messages.send(sender, "invalid-nickname");
            case VALID -> throw new IllegalStateException("Valid nicknames are not validation errors");
        }
    }

    private void reportDatabaseFailure(CommandSender sender, Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null
                ? error.getCause()
                : error;
        plugin.getLogger().severe("Nickname database operation failed: " + cause.getMessage());
        if (sender != null) {
            messages.send(sender, "database-error");
        }
    }

    private void runOnServerThread(Runnable task) {
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (plugin.isEnabled()) {
                task.run();
            }
        });
    }

    private static Player findOnlinePlayer(String name) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return player;
            }
        }
        return null;
    }
}
