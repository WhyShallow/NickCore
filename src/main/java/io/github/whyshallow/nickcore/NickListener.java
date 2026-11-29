package io.github.whyshallow.nickcore;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

final class NickListener implements Listener {
    private final NickManager manager;

    NickListener(NickManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        manager.applySavedNickname(event.getPlayer());
    }
}
