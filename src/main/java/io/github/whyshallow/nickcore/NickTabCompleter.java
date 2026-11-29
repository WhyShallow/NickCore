package io.github.whyshallow.nickcore;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

final class NickTabCompleter implements TabCompleter {
    private final NickCore plugin;
    private final NickStorage storage;

    NickTabCompleter(NickCore plugin, NickStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    @Override
    public java.util.List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("nickcore.use")) {
            return java.util.List.of();
        }

        if (args.length == 1) {
            Set<String> suggestions = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            if (sender.hasPermission("nickcore.reset")) {
                suggestions.add("reset");
            }
            if (sender.hasPermission("nickcore.reload")) {
                suggestions.add("reload");
            }
            addPlayerNames(sender, suggestions);
            return filter(suggestions, args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("reset")
                && sender.hasPermission("nickcore.reset")) {
            Set<String> suggestions = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            addPlayerNames(sender, suggestions);
            return filter(suggestions, args[1]);
        }
        return java.util.List.of();
    }

    private void addPlayerNames(CommandSender sender, Set<String> suggestions) {
        if (sender.hasPermission("nickcore.set") || sender.hasPermission("nickcore.reset")) {
            Bukkit.getOnlinePlayers().forEach(player -> suggestions.add(player.getName()));
            if (plugin.getConfig().getBoolean("offline-player-support", true)) {
                suggestions.addAll(storage.knownNames());
            }
        }
    }

    private static java.util.List<String> filter(Set<String> suggestions, String prefix) {
        String normalizedPrefix = prefix.toLowerCase(Locale.ROOT);
        return suggestions.stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(normalizedPrefix))
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
