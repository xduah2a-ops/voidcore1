package pl.voidmc.core.punish;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.punish.Punishment.Type;

public final class PunishListener implements Listener {
    private final VoidCore plugin;

    public PunishListener(VoidCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent e) {
        Punishment b = plugin.punishments().get(Type.BAN, e.getUniqueId());
        if (b != null) {
            e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, plugin.punishments().banScreen(b));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        Punishment m = plugin.punishments().get(Type.MUTE, e.getPlayer().getUniqueId());
        if (m == null) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage(plugin.prefix() + plugin.raw("muted-chat",
                "%reason%", m.reason, "%time%", plugin.punishments().remainingText(m)));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Punishment m = plugin.punishments().get(Type.MUTE, e.getPlayer().getUniqueId());
        if (m == null) return;
        String label = e.getMessage().substring(1).toLowerCase().split(" ")[0];
        if (label.contains(":")) label = label.substring(label.indexOf(':') + 1);
        if (plugin.getConfig().getStringList("mute.blocked-commands").contains(label)) {
            e.setCancelled(true);
            plugin.send(e.getPlayer(), "muted-command");
        }
    }
}
