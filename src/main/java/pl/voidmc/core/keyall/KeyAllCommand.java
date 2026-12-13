package pl.voidmc.core.keyall;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import pl.voidmc.core.VoidCore;

/** /keyall - te same komendy co automat, bez legendarnej. */
public final class KeyAllCommand implements CommandExecutor {
    private final VoidCore plugin;

    public KeyAllCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!s.hasPermission("voidcore.keyall")) {
            plugin.send(s, "no-permission");
            return true;
        }
        plugin.keyAll().runNormal();
        plugin.send(s, "keyall-manual");
        return true;
    }
}
