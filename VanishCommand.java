package com.kazet.vanish;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class VanishCommand implements CommandExecutor, TabCompleter {

    private final VanishPlugin plugin;
    private final VanishManager manager;

    public VanishCommand(VanishPlugin plugin, VanishManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("vanish.use")) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("list")) {
            List<String> names = new ArrayList<>();
            for (UUID id : manager.getVanished()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) names.add(p.getName());
            }
            sender.sendMessage(plugin.msg("list", "%players%", names.isEmpty() ? "-" : String.join(", ", names)));
            return true;
        }

        Player target;
        if (args.length >= 1) {
            if (!sender.hasPermission("vanish.other")) {
                sender.sendMessage(plugin.msg("no-permission"));
                return true;
            }
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(plugin.msg("player-not-found"));
                return true;
            }
        } else {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(plugin.msg("console-usage"));
                return true;
            }
            target = p;
        }

        boolean nowVanished = manager.toggle(target);
        target.sendMessage(plugin.msg(nowVanished ? "vanish-on" : "vanish-off"));
        if (!target.equals(sender)) {
            sender.sendMessage(plugin.msg(nowVanished ? "vanish-on-other" : "vanish-off-other",
                    "%player%", target.getName()));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1 && sender.hasPermission("vanish.use")) {
            String prefix = args[0].toLowerCase();
            if ("list".startsWith(prefix)) out.add("list");
            if (sender.hasPermission("vanish.other")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().toLowerCase().startsWith(prefix)) out.add(p.getName());
                }
            }
        }
        return out;
    }
}
