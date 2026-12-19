package pl.voidmc.core.util;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class GuiProtectListener implements Listener {
    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof VoidHolder) {
            e.setCancelled(true);
        }
    }
}
