package pl.voidmc.core.check;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CheckCommand implements CommandExecutor, TabCompleter {
    private final VoidCore plugin;

    public CheckCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!s.hasPermission("voidcore.check")) {
            plugin.send(s, "no-permission");
            return true;
        }
        if (a.length == 0) {
            plugin.send(s, "check-usage");
            return true;
        }
        if (a[0].equalsIgnoreCase("koniec") || a[0].equalsIgnoreCase("end")) {
            if (a.length < 2) {
                plugin.send(s, "check-usage");
                return true;
            }
            plugin.check().end(s, a[1]);
            return true;
        }
        if (!(s instanceof Player staff)) {
            plugin.send(s, "player-only");
            return true;
        }
        Player target = Bukkit.getPlayerExact(a[0]);
        if (target == null) {
            plugin.send(s, "player-not-found");
            return true;
        }
        plugin.check().start(staff, target);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("voidcore.check")) return out;
        if (a.length == 1) {
            String pre = a[0].toLowerCase(Locale.ROOT);
            if ("koniec".startsWith(pre)) out.add("koniec");
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(pre)) out.add(p.getName());
            }
        } else if (a.length == 2 && (a[0].equalsIgnoreCase("koniec") || a[0].equalsIgnoreCase("end"))) {
            for (String n : plugin.check().checkedNames()) {
                if (n.toLowerCase(Locale.ROOT).startsWith(a[1].toLowerCase(Locale.ROOT))) out.add(n);
            }
        }
        return out;
    }
}
