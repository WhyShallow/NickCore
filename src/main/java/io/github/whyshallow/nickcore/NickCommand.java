package io.github.whyshallow.nickcore;

import java.util.Arrays;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

final class NickCommand implements CommandExecutor {
    private final NickCore plugin;
    private final NickManager manager;
    private final MessageManager messages;

    NickCommand(NickCore plugin, NickManager manager, MessageManager messages) {
        this.plugin = plugin;
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("nickcore.use")) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("nickcore.reload")) {
                messages.send(sender, "no-permission");
                return true;
            }
            reload(sender);
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
            if (!sender.hasPermission("nickcore.reset")) {
                messages.send(sender, "no-permission");
                return true;
            }
            manager.resetNickname(sender, args[1]);
            return true;
        }
        if (args.length < 2) {
            messages.send(sender, "missing-arguments");
            return true;
        }
        if (!sender.hasPermission("nickcore.set")) {
            messages.send(sender, "no-permission");
            return true;
        }
        manager.setNickname(sender, args[0], String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
        return true;
    }

    private void reload(CommandSender sender) {
        plugin.reloadConfig();
        try {
            manager.reloadValidator(new NickValidator(plugin.getConfig()));
            plugin.applyPermissionDefaults();
            messages.send(sender, "reload");
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().severe("Invalid NickCore configuration: " + exception.getMessage());
            messages.send(sender, "reload-failed");
        }
    }
}
