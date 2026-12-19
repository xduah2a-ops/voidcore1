package pl.voidmc.core.punish;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.punish.Punishment.Type;
import pl.voidmc.core.util.TimeUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class PunishCommands implements CommandExecutor, TabCompleter {
    private final VoidCore plugin;

    public PunishCommands(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String n = c.getName().toLowerCase(Locale.ROOT);
        Type type = n.contains("ban") ? Type.BAN : Type.MUTE;
        String base = type == Type.BAN ? "ban" : "mute";
        switch (n) {
            case "voidban", "voidmute" -> punish(s, type, base, a);
            case "voidunban", "voidunmute" -> unpunish(s, type, base, a);
            default -> list(s, type, base);
        }
        return true;
    }

    private void punish(CommandSender s, Type type, String base, String[] a) {
        if (!s.hasPermission("voidcore." + base)) {
            plugin.send(s, "no-permission");
            return;
        }
        if (a.length == 0) {
            if (s instanceof Player p) {
                plugin.listGui().open(p, type);
            } else {
                plugin.send(s, "usage-" + base);
            }
            return;
        }
        OfflinePlayer target = resolve(a[0]);
        if (target == null) {
            plugin.send(s, "player-not-found");
            return;
        }
        if (a.length == 1) {
            if (s instanceof Player p) {
                plugin.punishGui().open(p, type, target);
            } else {
                plugin.send(s, "usage-" + base);
            }
            return;
        }
        if (a.length < 3) {
            plugin.send(s, "usage-" + base);
            return;
        }
        long dur = TimeUtil.parse(a[1]);
        if (dur == TimeUtil.INVALID) {
            plugin.send(s, "invalid-time");
            return;
        }
        String reason = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
        plugin.punishments().apply(type, s, target, dur, reason);
    }

    private void unpunish(CommandSender s, Type type, String base, String[] a) {
        if (!s.hasPermission("voidcore.un" + base)) {
            plugin.send(s, "no-permission");
            return;
        }
        if (a.length < 1) {
            plugin.send(s, "usage-un" + base);
            return;
        }
        OfflinePlayer target = resolve(a[0]);
        if (target == null) {
            plugin.send(s, "player-not-found");
            return;
        }
        if (!plugin.punishments().lift(type, s, target.getUniqueId())) {
            plugin.send(s, type == Type.BAN ? "not-banned" : "not-muted");
        }
    }

    private void list(CommandSender s, Type type, String base) {
        if (!s.hasPermission("voidcore.un" + base)) {
            plugin.send(s, "no-permission");
            return;
        }
        if (!(s instanceof Player p)) {
            plugin.send(s, "player-only");
            return;
        }
        plugin.listGui().open(p, type);
    }

    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer off = Bukkit.getOfflinePlayer(name);
        return off.hasPlayedBefore() ? off : null;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> out = new ArrayList<>();
        String n = c.getName().toLowerCase(Locale.ROOT);
        if (a.length == 1) {
            String pre = a[0].toLowerCase(Locale.ROOT);
            if (n.equals("voidunban") || n.equals("voidunmute")) {
                Type t = n.equals("voidunban") ? Type.BAN : Type.MUTE;
                for (Punishment p : plugin.punishments().list(t)) {
                    if (p.name.toLowerCase(Locale.ROOT).startsWith(pre)) out.add(p.name);
                }
            } else if (n.equals("voidban") || n.equals("voidmute")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().toLowerCase(Locale.ROOT).startsWith(pre)) out.add(p.getName());
                }
            }
        } else if (a.length == 2 && (n.equals("voidban") || n.equals("voidmute"))) {
            for (String t : List.of("30m", "1h", "1d", "7d", "30d", "perm")) {
                if (t.startsWith(a[1].toLowerCase(Locale.ROOT))) out.add(t);
            }
        }
        return out;
    }
}
