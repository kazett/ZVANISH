package com.kazet.vanish;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class VanishListener implements Listener {

    private final VanishPlugin plugin;
    private final VanishManager manager;

    public VanishListener(VanishPlugin plugin, VanishManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        // Player yang baru masuk: sembunyikan semua yang lagi vanish darinya
        manager.hideVanishedFrom(p);

        if (manager.isVanished(p)) {
            // Dia masih vanish dari sesi sebelumnya: no join message, hide dari semua orang
            e.joinMessage(null);
            manager.applyHidden(p);
            p.sendMessage(plugin.msg("still-vanished"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (manager.isVanished(p)) {
            e.quitMessage(null);
            if (!plugin.getConfig().getBoolean("persist-on-relog", true)) {
                manager.forget(p);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAdvancement(PlayerAdvancementDoneEvent e) {
        if (plugin.getConfig().getBoolean("hide-advancements", true) && manager.isVanished(e.getPlayer())) {
            e.message(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        if (plugin.getConfig().getBoolean("hide-death-messages", true) && manager.isVanished(e.getPlayer())) {
            e.deathMessage(null);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        if (plugin.getConfig().getBoolean("block-chat-while-vanished", true) && manager.isVanished(e.getPlayer())) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(plugin.msg("chat-blocked"));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent e) {
        if (e.getTarget() instanceof Player p && manager.isVanished(p)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!plugin.getConfig().getBoolean("block-item-pickup", true)) return;
        if (e.getEntity() instanceof Player p && manager.isVanished(p)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    @SuppressWarnings("deprecation")
    public void onPing(PaperServerListPingEvent e) {
        e.setNumPlayers(manager.visibleOnlineCount());
        e.getPlayerSample().removeIf(profile -> profile.getId() != null && manager.isVanished(profile.getId()));
    }
}
