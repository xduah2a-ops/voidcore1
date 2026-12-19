package pl.voidmc.core.world;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import pl.voidmc.core.VoidCore;

/** Blokada Endu: tp do Endu niemozliwe, portal = teleport na spawn. */
public final class EndListener implements Listener {
    private final VoidCore plugin;

    public EndListener(VoidCore plugin) {
        this.plugin = plugin;
    }

    private boolean entersEnd(Location from, Location to) {
        if (to == null || to.getWorld() == null) return false;
        if (to.getWorld().getEnvironment() != World.Environment.THE_END) return false;
        return from == null || from.getWorld() == null || !from.getWorld().equals(to.getWorld());
    }

    private void handle(Player p, TeleportCause cause) {
        if (cause == TeleportCause.END_PORTAL) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (plugin.combat().isTagged(p)) {
                    plugin.send(p, "combat-region-blocked");
                    return;
                }
                p.teleport(plugin.getSpawn());
                plugin.send(p, "end-portal");
            });
        } else {
            plugin.send(p, "end-blocked");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (!entersEnd(e.getFrom(), e.getTo())) return;
        if (e.getPlayer().hasPermission("voidcore.end.bypass")) return;
        e.setCancelled(true);
        handle(e.getPlayer(), e.getCause());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (!entersEnd(e.getFrom(), e.getTo())) return;
        if (e.getPlayer().hasPermission("voidcore.end.bypass")) return;
        e.setCancelled(true);
        handle(e.getPlayer(), e.getCause());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent e) {
        if (entersEnd(e.getFrom(), e.getTo())) e.setCancelled(true);
    }
}
