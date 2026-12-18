package com.kazet.vanish;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class VanishPlugin extends JavaPlugin {

    private VanishManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new VanishManager(this);

        Bukkit.getPluginManager().registerEvents(new VanishListener(this, manager), this);

        PluginCommand cmd = getCommand("vanish");
        if (cmd != null) {
            VanishCommand handler = new VanishCommand(this, manager);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        // Action bar pengingat buat yang lagi vanish
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!getConfig().getBoolean("actionbar", true)) return;
            Component bar = colorize(getConfig().getString("messages.actionbar", "&aVANISH ON"));
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (manager.isVanished(p)) {
                    p.sendActionBar(bar);
                }
            }
        }, 40L, 40L);
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            // Biar pas server stop, semua orang kelihatan normal lagi di sesi berikutnya
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.setSleepingIgnored(false);
            }
            manager.save();
        }
    }

    public Component colorize(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text == null ? "" : text);
    }

    public Component msg(String path) {
        String prefix = getConfig().getString("messages.prefix", "");
        String body = getConfig().getString("messages." + path, path);
        return colorize(prefix + body);
    }

    public Component msg(String path, String placeholder, String value) {
        String prefix = getConfig().getString("messages.prefix", "");
        String body = getConfig().getString("messages." + path, path).replace(placeholder, value);
        return colorize(prefix + body);
    }
}
