package pl.voidmc.core.blade;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** /ostrze give [gracz] [ilosc]  |  /ostrze set <procent> */
public final class BladeCommand implements CommandExecutor, TabCompleter {
    private final VoidCore plugin;

    public BladeCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 0) {
            plugin.send(s, "blade-usage");
            return true;
        }
        if (a[0].equalsIgnoreCase("give")) {
            if (!s.hasPermission("voidcore.blade.give")) {
                plugin.send(s, "no-permission");
                return true;
            }
            Player target = null;
            if (a.length > 1) {
                target = Bukkit.getPlayerExact(a[1]);
            } else if (s instanceof Player p) {
                target = p;
            }
            if (target == null) {
                plugin.send(s, "player-not-found");
                return true;
            }
            int amount = 1;
            if (a.length > 2) {
                try {
                    amount = Integer.parseInt(a[2]);
                } catch (NumberFormatException ex) {
                    plugin.send(s, "blade-usage");
                    return true;
                }
            }
            amount = Math.max(1, Math.min(64, amount));
            Map<Integer, ItemStack> left = target.getInventory().addItem(plugin.blades().createItem(amount));
            for (ItemStack rest : left.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), rest);
            }
            plugin.send(s, "blade-given", "%amount%", String.valueOf(amount), "%player%", target.getName());
            if (!target.equals(s)) plugin.send(target, "blade-received", "%amount%", String.valueOf(amount));
            return true;
        }
        if (a[0].equalsIgnoreCase("set")) {
            if (!s.hasPermission("voidcore.blade.set")) {
                plugin.send(s, "no-permission");
                return true;
            }
            if (!(s instanceof Player p)) {
                plugin.send(s, "player-only");
                return true;
            }
            if (a.length < 2) {
                plugin.send(s, "blade-usage");
                return true;
            }
            int pct;
            try {
                pct = Integer.parseInt(a[1]);
            } catch (NumberFormatException ex) {
                plugin.send(s, "blade-invalid-number");
                return true;
            }
            if (pct < -100 || pct > 1000) {
                plugin.send(s, "blade-invalid-number");
                return true;
            }
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (!BladeManager.isSword(hand)) {
                plugin.send(s, "blade-hold-sword");
                return true;
            }
            p.getInventory().setItemInMainHand(plugin.blades().applyPercent(hand, pct));
            plugin.send(s, "blade-set", "%percent%", BladeManager.colored(pct));
            return true;
        }
        plugin.send(s, "blade-usage");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            for (String x : List.of("give", "set")) {
                if (x.startsWith(a[0].toLowerCase(Locale.ROOT))) out.add(x);
            }
        } else if (a.length == 2 && a[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(a[1].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        }
        return out;
    }
}
