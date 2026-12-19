package pl.voidmc.core.blade;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Items;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.util.VoidHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** GUI Ostrza: wkladasz miecz w srodkowy slot i losujesz zmianke (procent dodatkowych obrazen). */
public final class BladeGui implements Listener {
    private static final int INFO_SLOT = 11;
    private static final int SWORD_SLOT = 13;
    private static final int ROLL_SLOT = 15;
    private static final int ODDS_SLOT = 22;

    private final VoidCore plugin;

    public BladeGui(VoidCore plugin) {
        this.plugin = plugin;
    }

    public static final class Session implements VoidHolder {
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public void open(Player p) {
        Session s = new Session();
        s.inv = Bukkit.createInventory(s, 27, Text.c(plugin.getConfig().getString("blade.gui-title", "&5&lOSTRZE")));
        ItemStack pane = Items.make(Material.PURPLE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) {
            if (i != SWORD_SLOT) s.inv.setItem(i, pane);
        }
        render(s, p);
        p.openInventory(s.inv);
    }

    private void render(Session s, Player p) {
        BladeManager bm = plugin.blades();
        ItemStack sword = s.inv.getItem(SWORD_SLOT);
        boolean has = BladeManager.isSword(sword);

        if (has) {
            Integer cur = bm.getPercent(sword);
            if (cur != null) {
                s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&5Obecna zmianka: " + BladeManager.colored(cur),
                        "&7Nowe losowanie &cnadpisze &7ta wartosc."));
            } else {
                s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&7Ten miecz nie ma jeszcze zmianki",
                        "&7Kliknij &5LOSUJ&7, aby ja wylosowac."));
            }
        } else {
            s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&dWloz miecz",
                    "&7Kliknij miecz w swoim ekwipunku,", "&7a trafi do srodkowego slotu."));
        }

        s.inv.setItem(ROLL_SLOT, Items.make(Material.ENCHANTING_TABLE, "&5&lLOSUJ ZMIANKE",
                "&7Koszt: &f1x Ostrze",
                "&7Posiadasz: &f" + bm.countItems(p) + "x",
                "",
                "&eKliknij aby wylosowac"));

        List<String> odds = new ArrayList<>();
        odds.add("&7Szansa na wylosowanie:");
        for (BladeManager.Range r : bm.ranges()) {
            odds.add("&f" + signed(r.from) + "% &7do &f" + signed(r.to) + "%&7: &d" + BladeManager.fmt(r.chance) + "%");
        }
        s.inv.setItem(ODDS_SLOT, Items.make(Material.BOOK, "&5Szanse", odds));
    }

    private static String signed(int v) {
        return (v > 0 ? "+" : "") + v;
    }

    private void give(Player p, ItemStack item) {
        if (p.isDead()) {
            p.getWorld().dropItemNaturally(p.getLocation(), item);
            return;
        }
        Map<Integer, ItemStack> left = p.getInventory().addItem(item);
        for (ItemStack rest : left.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Session s)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory top = e.getInventory();
        Inventory clicked = e.getClickedInventory();
        if (clicked == null) return;

        if (clicked == top) {
            int slot = e.getRawSlot();
            if (slot == SWORD_SLOT) {
                ItemStack inSlot = top.getItem(SWORD_SLOT);
                ItemStack cursor = e.getCursor();
                if (inSlot != null && inSlot.getType() != Material.AIR) {
                    top.setItem(SWORD_SLOT, null);
                    give(p, inSlot);
                } else if (BladeManager.isSword(cursor)) {
                    top.setItem(SWORD_SLOT, cursor.clone());
                    p.setItemOnCursor(null);
                }
                render(s, p);
            } else if (slot == ROLL_SLOT) {
                roll(p, s);
            }
        } else {
            // klik w ekwipunku gracza - przenies miecz do slotu
            ItemStack it = e.getCurrentItem();
            ItemStack inSlot = top.getItem(SWORD_SLOT);
            boolean empty = inSlot == null || inSlot.getType() == Material.AIR;
            if (BladeManager.isSword(it) && empty) {
                top.setItem(SWORD_SLOT, it.clone());
                e.setCurrentItem(null);
                render(s, p);
            }
        }
    }

    private void roll(Player p, Session s) {
        BladeManager bm = plugin.blades();
        ItemStack sword = s.inv.getItem(SWORD_SLOT);
        if (!BladeManager.isSword(sword)) {
            plugin.send(p, "blade-no-sword");
            return;
        }
        if (bm.getPercent(sword) != null && !plugin.getConfig().getBoolean("blade.allow-reroll", true)) {
            plugin.send(p, "blade-already");
            return;
        }
        if (!bm.consumeItem(p)) {
            plugin.send(p, "blade-no-item");
            return;
        }
        int pct = bm.roll();
        s.inv.setItem(SWORD_SLOT, bm.applyPercent(sword, pct));
        render(s, p);

        String shown = BladeManager.colored(pct);
        plugin.send(p, "blade-rolled", "%percent%", shown);
        int bc = plugin.getConfig().getInt("blade.broadcast-from", 50);
        if (pct >= bc) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            Bukkit.broadcastMessage(plugin.prefix() + plugin.raw("blade-rolled-broadcast",
                    "%player%", p.getName(), "%percent%", shown));
        } else {
            p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof Session)) return;
        ItemStack it = e.getInventory().getItem(SWORD_SLOT);
        if (it != null && it.getType() != Material.AIR && e.getPlayer() instanceof Player p) {
            e.getInventory().setItem(SWORD_SLOT, null);
            give(p, it);
        }
    }
}
