package pl.voidmc.core.vanish;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;

public final class VanishCommand implements CommandExecutor {
    private final VoidCore plugin;

    public VanishCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) {
            plugin.send(s, "player-only");
            return true;
        }
        if (!p.hasPermission("voidcore.vanish")) {
            plugin.send(p, "no-permission");
            return true;
        }
        boolean on = plugin.vanish().toggle(p);
        plugin.send(p, on ? "vanish-on" : "vanish-off");
        return true;
    }
}
