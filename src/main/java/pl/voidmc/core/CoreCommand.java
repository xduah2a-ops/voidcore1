package pl.voidmc.core;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class CoreCommand implements CommandExecutor, TabCompleter {
    private final VoidCore plugin;

    public CoreCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!s.hasPermission("voidcore.admin")) {
            plugin.send(s, "no-permission");
            return true;
        }
        if (a.length == 0) {
            s.sendMessage(plugin.prefix() + "/voidcore reload | setspawn | setcheck");
            return true;
        }
        if (a[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            plugin.send(s, "reload");
        } else if (a[0].equalsIgnoreCase("setspawn")) {
            if (!(s instanceof Player p)) {
                plugin.send(s, "player-only");
                return true;
            }
            Location loc = p.getLocation();
            plugin.getConfig().set("spawn.custom.enabled", true);
            plugin.getConfig().set("spawn.custom.world", loc.getWorld().getName());
            plugin.getConfig().set("spawn.custom.x", loc.getX());
            plugin.getConfig().set("spawn.custom.y", loc.getY());
            plugin.getConfig().set("spawn.custom.z", loc.getZ());
            plugin.getConfig().set("spawn.custom.yaw", (double) loc.getYaw());
            plugin.getConfig().set("spawn.custom.pitch", (double) loc.getPitch());
            plugin.saveConfig();
            plugin.send(s, "spawn-set");
        } else if (a[0].equalsIgnoreCase("setcheck")) {
            if (!(s instanceof Player p)) {
                plugin.send(s, "player-only");
                return true;
            }
            Location loc = p.getLocation();
            plugin.getConfig().set("check.location-set", true);
            plugin.getConfig().set("check.world", loc.getWorld().getName());
            plugin.getConfig().set("check.x", loc.getX());
            plugin.getConfig().set("check.y", loc.getY());
            plugin.getConfig().set("check.z", loc.getZ());
            plugin.getConfig().set("check.yaw", (double) loc.getYaw());
            plugin.getConfig().set("check.pitch", (double) loc.getPitch());
            plugin.saveConfig();
            plugin.send(s, "check-set");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            for (String x : List.of("reload", "setspawn", "setcheck")) {
                if (x.startsWith(a[0].toLowerCase())) out.add(x);
            }
        }
        return out;
    }
}
