package io.github.whyshallow.nickcore;

import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

final class MessageManager {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final NickCore plugin;

    MessageManager(NickCore plugin) {
        this.plugin = plugin;
    }

    void send(CommandSender recipient, String key) {
        send(recipient, key, Map.of());
    }

    void send(CommandSender recipient, String key, Map<String, String> placeholders) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, "&cMissing message: " + key);
        for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
            String token = "{" + placeholder.getKey() + "}";
            prefix = prefix.replace(token, placeholder.getValue());
            message = message.replace(token, placeholder.getValue());
        }
        recipient.sendMessage(LEGACY.deserialize(prefix + message));
    }

    Component nicknameComponent(String nickname) {
        return LEGACY.deserialize(nickname);
    }
}
