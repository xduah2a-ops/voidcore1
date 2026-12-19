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
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Items;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.util.VoidHolder;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * GUI Ostrza (5 rzedow):
 * wkladasz miecz w srodkowy slot, klikasz LOSUJ - krotka animacja i miecz dostaje zmianke.
 */
public final class BladeGui implements Listener {
    private static final int SIZE = 45;
    private static final int DYE_SLOT = 4;
    private static final int INFO_SLOT = 20;
    private static final int SWORD_SLOT = 22;
    private static final int ROLL_SLOT = 24;
    private static final int CLOSE_SLOT = 40;
    private static final int[] RING = {12, 13, 14, 21, 23, 30, 31, 32};
    private static final int FRAMES = 14;

    private static final Material[] CYCLE = {
            Material.MAGENTA_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE,
            Material.PINK_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.BLUE_STAINED_GLASS_PANE
    };

    private final VoidCore plugin;

    public BladeGui(VoidCore plugin) {
        this.plugin = plugin;
    }

    public static final class Session implements VoidHolder {
        Inventory inv;
        boolean rolling;
        int pending;
        BukkitTask task;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    // ---------- otwieranie i rysowanie ----------

    public void open(Player p) {
        Session s = new Session();
        s.inv = Bukkit.createInventory(s, SIZE, Text.c(plugin.getConfig().getString("blade.gui-title", "&5&lOSTRZE")));

        ItemStack black = Items.make(Material.BLACK_STAINED_GLASS_PANE, " ");
        ItemStack purple = Items.make(Material.PURPLE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < SIZE; i++) {
            int row = i / 9;
            int col = i % 9;
            boolean border = row == 0 || row == SIZE / 9 - 1 || col == 0 || col == 8;
            s.inv.setItem(i, border ? purple : black);
        }
        setRing(s, Material.MAGENTA_STAINED_GLASS_PANE);
        render(s, p);
        p.openInventory(s.inv);
    }

    private void setRing(Session s, Material mat) {
        ItemStack pane = Items.make(mat, " ");
        for (int slot : RING) s.inv.setItem(slot, pane);
    }

    private void render(Session s, Player p) {
        BladeManager bm = plugin.blades();
        ItemStack sword = s.inv.getItem(SWORD_SLOT);
        boolean has = BladeManager.isSword(sword);

        if (!has) {
            s.inv.setItem(SWORD_SLOT, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&d▶ Włóż miecz ◀",
                    "&7Kliknij miecz w swoim ekwipunku,", "&7a trafi w to miejsce."));
        }

        // posiadane Ostrza
        int have = bm.countItems(p);
        s.inv.setItem(DYE_SLOT, Items.make(Material.PURPLE_DYE, "&5&lOstrze",
                "&7Posiadasz: &f" + have + "x", "&7Jedno losowanie zużywa &f1x&7."));

        // aktualna zmianka (domyslnie 0%)
        if (has) {
            int cur = bm.getPercentOrZero(sword);
            s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&5Zmianka miecza: " + BladeManager.colored(cur),
                    "&7Obrażenia miecza: " + BladeManager.colored(cur),
                    "",
                    plugin.getConfig().getBoolean("blade.allow-reroll", true)
                            ? "&7Nowe losowanie &cnadpisze &7tę wartość."
                            : "&7Zmiankę można wylosować tylko raz."));
        } else {
            s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&7Zmianka miecza: &80%",
                    "&7Włóż miecz, aby zobaczyć jego zmiankę."));
        }

        // przycisk losowania
        if (s.rolling) {
            s.inv.setItem(ROLL_SLOT, Items.make(Material.CLOCK, "&d&lLosowanie...", "&7Poczekaj chwilę."));
        } else if (have > 0 && has) {
            s.inv.setItem(ROLL_SLOT, Items.make(Material.ENCHANTING_TABLE, "&5&lLOSUJ ZMIANKĘ",
                    "&7Koszt: &f1x Ostrze", "", "&eKliknij, aby wylosować"));
        } else if (!has) {
            s.inv.setItem(ROLL_SLOT, Items.make(Material.BARRIER, "&c&lLOSUJ ZMIANKĘ", "&7Najpierw włóż miecz."));
        } else {
            s.inv.setItem(ROLL_SLOT, Items.make(Material.BARRIER, "&c&lLOSUJ ZMIANKĘ", "&7Nie masz przedmiotu &5Ostrze&7."));
        }

        s.inv.setItem(CLOSE_SLOT, Items.make(Material.RED_STAINED_GLASS_PANE, "&c&lZAMKNIJ",
                "&7Miecz wróci do Twojego ekwipunku."));
    }

    // ---------- klikniecia ----------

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
        if (s.rolling) return;
        Inventory top = e.getInventory();
        Inventory clicked = e.getClickedInventory();
        if (clicked == null) return;

        if (clicked == top) {
            int slot = e.getRawSlot();
            if (slot == SWORD_SLOT) {
                ItemStack inSlot = top.getItem(SWORD_SLOT);
                ItemStack cursor = e.getCursor();
                if (BladeManager.isSword(inSlot)) {
                    top.setItem(SWORD_SLOT, null);
                    give(p, inSlot);
                } else if (BladeManager.isSword(cursor)) {
                    top.setItem(SWORD_SLOT, cursor.clone());
                    p.setItemOnCursor(null);
                }
                render(s, p);
            } else if (slot == ROLL_SLOT) {
                startRoll(p, s);
            } else if (slot == CLOSE_SLOT) {
                Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
            }
        } else {
            // klik w ekwipunku gracza - przenies miecz do slotu
            ItemStack it = e.getCurrentItem();
            if (BladeManager.isSword(it) && !BladeManager.isSword(top.getItem(SWORD_SLOT))) {
                top.setItem(SWORD_SLOT, it.clone());
                e.setCurrentItem(null);
                render(s, p);
            }
        }
    }

    // ---------- losowanie z animacja ----------

    private void startRoll(Player p, Session s) {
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
        s.pending = bm.roll();   // wynik jest znany z gory, animacja jest tylko pokazem
        s.rolling = true;
        render(s, p);

        s.task = new BukkitRunnable() {
            int frame = 0;

            @Override
            public void run() {
                frame++;
                if (frame >= FRAMES || !p.isOnline()) {
                    finish(s, p);
                    return;
                }
                int shown = ThreadLocalRandom.current().nextInt(-15, 56);
                if (shown == 0) shown = 1;
                s.inv.setItem(INFO_SLOT, Items.make(Material.PAPER, "&5Losowanie: " + BladeManager.colored(shown),
                        "&7Trwa losowanie zmianki..."));
                setRing(s, CYCLE[frame % CYCLE.length]);
                p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f + frame * 0.05f);
            }
        }.runTaskTimer(plugin, 0L, 3L);
    }

    private void finish(Session s, Player p) {
        if (!s.rolling) return;
        s.rolling = false;
        if (s.task != null) {
            s.task.cancel();
            s.task = null;
        }
        BladeManager bm = plugin.blades();
        ItemStack sword = s.inv.getItem(SWORD_SLOT);
        if (BladeManager.isSword(sword)) {
            s.inv.setItem(SWORD_SLOT, bm.applyPercent(sword, s.pending));
        }
        setRing(s, Material.MAGENTA_STAINED_GLASS_PANE);
        render(s, p);

        String shown = BladeManager.colored(s.pending);
        plugin.send(p, "blade-rolled", "%percent%", shown);
        int bc = plugin.getConfig().getInt("blade.broadcast-from", 50);
        if (s.pending >= bc) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            Bukkit.broadcastMessage(plugin.prefix() + plugin.raw("blade-rolled-broadcast",
                    "%player%", p.getName(), "%percent%", shown));
        } else {
            p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof Session s)) return;
        if (!(e.getPlayer() instanceof Player p)) return;
        if (s.rolling) finish(s, p);   // zamkniecie w trakcie animacji - wynik i tak zostaje nadany
        ItemStack it = e.getInventory().getItem(SWORD_SLOT);
        if (BladeManager.isSword(it)) {
            e.getInventory().setItem(SWORD_SLOT, null);
            give(p, it);
        }
    }
}
