package pl.voidmc.core.world;

import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import pl.voidmc.core.VoidCore;

/** Blokada kopania Ancient Debris. */
public final class DebrisListener implements Listener {
    private final VoidCore plugin;

    public DebrisListener(VoidCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (e.getBlock().getType() != Material.ANCIENT_DEBRIS) return;
        if (e.getPlayer().hasPermission("voidcore.debris.bypass")) return;
        e.setCancelled(true);
        plugin.send(e.getPlayer(), "debris-blocked");
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> b.getType() == Material.ANCIENT_DEBRIS);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> b.getType() == Material.ANCIENT_DEBRIS);
    }
}
