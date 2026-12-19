package pl.voidmc.core.blade;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;

public final class BladeListener implements Listener {
    private final VoidCore plugin;

    public BladeListener(VoidCore plugin) {
        this.plugin = plugin;
    }

    /** PPM Ostrzem otwiera GUI. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        if (!plugin.blades().isBladeItem(e.getItem())) return;
        e.setCancelled(true);
        plugin.bladeGui().open(e.getPlayer());
    }

    /** Nie farbuj owiec itp. fioletowym barwnikiem "Ostrze". */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        ItemStack it = e.getPlayer().getInventory().getItem(e.getHand());
        if (plugin.blades().isBladeItem(it)) {
            e.setCancelled(true);
            if (e.getHand() == EquipmentSlot.HAND) plugin.bladeGui().open(e.getPlayer());
        }
    }

    /** Ostrze nie moze byc skladnikiem craftingu. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent e) {
        for (ItemStack it : e.getInventory().getMatrix()) {
            if (plugin.blades().isBladeItem(it)) {
                e.getInventory().setResult(null);
                return;
            }
        }
    }

    /** Zmianka: obrazenia * (1 + procent/100). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p)) return;
        if (!(e.getEntity() instanceof LivingEntity)) return;
        DamageCause c = e.getCause();
        if (c != DamageCause.ENTITY_ATTACK && c != DamageCause.ENTITY_SWEEP_ATTACK) return;
        Integer pct = plugin.blades().getPercent(p.getInventory().getItemInMainHand());
        if (pct == null || pct == 0) return;
        double mult = Math.max(0.0, 1.0 + pct / 100.0);
        e.setDamage(e.getDamage() * mult);
    }
}
