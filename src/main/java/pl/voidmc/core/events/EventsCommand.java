package pl.voidmc.core.events;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;

import java.util.ArrayList;
import java.util.List;

public final class EventsCommand implements CommandExecutor, TabCompleter {
    private final VoidCore plugin;

    public EventsCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 0) {
            if (!(s instanceof Player p)) {
                plugin.send(s, "player-only");
                return true;
            }
            plugin.eventMenu().open(p);
            return true;
        }
        if (a[0].equalsIgnoreCase("toggle")) {
            if (!s.hasPermission("voidcore.events.admin")) {
                plugin.send(s, "no-permission");
                return true;
            }
            if (a.length < 2) {
                plugin.send(s, "events-usage");
                return true;
            }
            Boolean state = plugin.eventMenu().toggle(a[1]);
            if (state == null) {
                plugin.send(s, "events-unknown");
            } else {
                plugin.send(s, "events-toggled", "%id%", a[1], "%state%", state ? "&aAKTYWNY" : "&cNIEAKTYWNY");
            }
            return true;
        }
        plugin.send(s, "events-usage");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("voidcore.events.admin")) return out;
        if (a.length == 1 && "toggle".startsWith(a[0].toLowerCase())) out.add("toggle");
        if (a.length == 2 && a[0].equalsIgnoreCase("toggle")) {
            ConfigurationSection sec = plugin.getConfig().getConfigurationSection("events.list");
            if (sec != null) {
                for (String k : sec.getKeys(false)) {
                    if (k.toLowerCase().startsWith(a[1].toLowerCase())) out.add(k);
                }
            }
        }
        return out;
    }
}
