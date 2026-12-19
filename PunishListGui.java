package pl.voidmc.core.punish;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.punish.Punishment.Type;
import pl.voidmc.core.util.Items;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.util.VoidHolder;

import java.util.ArrayList;
import java.util.List;

/** GUI z lista aktywnych banow / mute. Klik = zdjecie kary. */
public final class PunishListGui implements Listener {
    private final VoidCore plugin;

    public PunishListGui(VoidCore plugin) {
        this.plugin = plugin;
    }

    public static final class View implements VoidHolder {
        final Type type;
        int page;
        Inventory inv;
        List<Punishment> entries = new ArrayList<>();

        View(Type type, int page) {
            this.type = type;
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public void open(Player p, Type type) {
        View v = new View(type, 0);
        v.inv = Bukkit.createInventory(v, 54, Text.c(type == Type.BAN ? "&4&lAKTYWNE BANY" : "&6&lAKTYWNE MUTE"));
        render(v);
        p.openInventory(v.inv);
    }

    private void render(View v) {
        v.entries = plugin.punishments().list(v.type);
        int max = Math.max(0, (v.entries.size() - 1) / 45);
        if (v.page > max) v.page = max;
        if (v.page < 0) v.page = 0;
        v.inv.clear();

        for (int i = 0; i < 45; i++) {
            int idx = v.page * 45 + i;
            if (idx >= v.entries.size()) break;
            Punishment p = v.entries.get(idx);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof SkullMeta sm) {
                sm.setOwningPlayer(Bukkit.getOfflinePlayer(p.uuid));
                sm.setDisplayName(Text.c("&f" + p.name));
                List<String> lore = new ArrayList<>();
                lore.add(Text.c("&7Powod: &f" + p.reason));
                lore.add(Text.c("&7Nalozyl: &f" + p.admin));
                lore.add(Text.c("&7Pozostalo: &f" + plugin.punishments().remainingText(p)));
                lore.add("");
                lore.add(Text.c("&eKliknij aby zdjac kare"));
                sm.setLore(lore);
                head.setItemMeta(sm);
            }
            v.inv.setItem(i, head);
        }
        ItemStack pane = Items.make(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) v.inv.setItem(i, pane);
        if (v.page > 0) v.inv.setItem(45, Items.make(Material.ARROW, "&e« Poprzednia strona"));
        if (v.page < max) v.inv.setItem(53, Items.make(Material.ARROW, "&eNastepna strona »"));
        v.inv.setItem(49, Items.make(Material.BOOK, "&7Strona &f" + (v.page + 1) + "&7/&f" + (max + 1),
                "&7Lacznie: &f" + v.entries.size()));
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof View v)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getInventory()) return;
        int slot = e.getRawSlot();
        if (slot == 45) {
            v.page--;
            render(v);
        } else if (slot == 53) {
            v.page++;
            render(v);
        } else if (slot >= 0 && slot < 45) {
            int idx = v.page * 45 + slot;
            if (idx >= v.entries.size()) return;
            String perm = v.type == Type.BAN ? "voidcore.unban" : "voidcore.unmute";
            if (!p.hasPermission(perm)) {
                plugin.send(p, "no-permission");
                return;
            }
            plugin.punishments().lift(v.type, p, v.entries.get(idx).uuid);
            render(v);
        }
    }
}
