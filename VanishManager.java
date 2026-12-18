package com.kazet.vanish;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class VanishManager {

    public static final String SEE_PERMISSION = "vanish.see";

    private final VanishPlugin plugin;
    private final Set<UUID> vanished = new HashSet<>();
    private final File dataFile;

    public VanishManager(VanishPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    private void load() {
        if (!dataFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(dataFile);
        for (String s : yml.getStringList("vanished")) {
            try {
                vanished.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        List<String> list = new ArrayList<>();
        for (UUID id : vanished) list.add(id.toString());
        yml.set("vanished", list);
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal nyimpen data.yml: " + e.getMessage());
        }
    }

    public boolean isVanished(Player p) {
        return vanished.contains(p.getUniqueId());
    }

    public boolean isVanished(UUID id) {
        return vanished.contains(id);
    }

    public Set<UUID> getVanished() {
        return vanished;
    }

    /** Dipanggil pas player lagi vanish dan baru masuk: set ulang efeknya tanpa broadcast. */
    public void applyHidden(Player p) {
        p.setSleepingIgnored(true);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(p)) continue;
            if (other.hasPermission(SEE_PERMISSION)) {
                other.showPlayer(plugin, p);
            } else {
                other.hidePlayer(plugin, p);
            }
        }
    }

    /** Dipanggil pas player biasa baru masuk: sembunyikan semua yang lagi vanish darinya. */
    public void hideVanishedFrom(Player viewer) {
        for (UUID id : vanished) {
            Player v = Bukkit.getPlayer(id);
            if (v == null || v.equals(viewer)) continue;
            if (viewer.hasPermission(SEE_PERMISSION)) {
                viewer.showPlayer(plugin, v);
            } else {
                viewer.hidePlayer(plugin, v);
            }
        }
    }

    public void vanish(Player p) {
        if (!vanished.add(p.getUniqueId())) return;
        applyHidden(p);

        if (plugin.getConfig().getBoolean("send-fake-leave", true)) {
            broadcastFake("fake-leave-message", "&e%player% left the game", p);
        }
        save();
    }

    public void unvanish(Player p) {
        if (!vanished.remove(p.getUniqueId())) return;
        p.setSleepingIgnored(false);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(p)) continue;
            other.showPlayer(plugin, p);
        }

        if (plugin.getConfig().getBoolean("send-fake-join", true)) {
            broadcastFake("fake-join-message", "&e%player% joined the game", p);
        }
        save();
    }

    public boolean toggle(Player p) {
        if (isVanished(p)) {
            unvanish(p);
            return false;
        }
        vanish(p);
        return true;
    }

    /** Hapus dari set tanpa efek apa-apa (dipakai kalau persist-on-relog = false). */
    public void forget(Player p) {
        if (vanished.remove(p.getUniqueId())) {
            p.setSleepingIgnored(false);
            save();
        }
    }

    private void broadcastFake(String key, String def, Player p) {
        String raw = plugin.getConfig().getString(key, def).replace("%player%", p.getName());
        Component c = plugin.colorize(raw);
        Bukkit.broadcast(c);
    }

    public int visibleOnlineCount() {
        int n = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isVanished(p)) n++;
        }
        return n;
    }
}
