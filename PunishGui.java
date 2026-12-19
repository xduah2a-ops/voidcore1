package pl.voidmc.core.punish;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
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
import pl.voidmc.core.util.TimeUtil;
import pl.voidmc.core.util.VoidHolder;

import java.util.List;
import java.util.UUID;

/**
 * GUI dla /voidban <gracz> i /voidmute <gracz>.
 * Klikasz powod i czas (w dowolnej kolejnosci) - po wybraniu obu kara nadaje sie
 * od razu, a GUI sie zamyka.
 */
public final class PunishGui implements Listener {
    private static final int[] DUR = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] RSN = {19, 20, 21, 22, 23, 24, 25};
    private static final int CANCEL = 31;

    private final VoidCore plugin;

    public PunishGui(VoidCore plugin) {
        this.plugin = plugin;
    }

    public static final class Session implements VoidHolder {
        final Type type;
        final UUID target;
        final String targetName;
        String duration;
        String reason;
        boolean done;
        Inventory inv;

        Session(Type type, UUID target, String targetName) {
            this.type = type;
            this.target = target;
            this.targetName = targetName;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public void open(Player admin, Type type, OfflinePlayer target) {
        Session s = new Session(type, target.getUniqueId(), target.getName() == null ? "?" : target.getName());
        String title = (type == Type.BAN ? "&4&lBAN &8» &f" : "&6&lMUTE &8» &f") + s.targetName;
        s.inv = Bukkit.createInventory(s, 36, Text.c(title));
        render(s);
        admin.openInventory(s.inv);
    }

    private List<String> durations() {
        List<String> l = plugin.getConfig().getStringList("gui.durations");
        return l.size() > 7 ? l.subList(0, 7) : l;
    }

    private List<String> reasons(Type type) {
        List<String> l = plugin.getConfig().getStringList(type == Type.BAN ? "gui.ban-reasons" : "gui.mute-reasons");
        return l.size() > 7 ? l.subList(0, 7) : l;
    }

    private void render(Session s) {
        Inventory inv = s.inv;
        inv.clear();
        ItemStack pane = Items.make(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta sm) {
            sm.setOwningPlayer(Bukkit.getOfflinePlayer(s.target));
            sm.setDisplayName(Text.c("&f" + s.targetName));
            sm.setLore(List.of(
                    Text.c(s.type == Type.BAN ? "&cBanowanie gracza" : "&6Wyciszanie gracza"),
                    Text.c("&7Wybierz &fpowod &7i &fczas &7- kara nadaje sie po wybraniu obu.")));
            head.setItemMeta(sm);
        }
        inv.setItem(4, head);

        inv.setItem(9, Items.make(Material.OAK_SIGN, "&e&lCZAS &8➜"));
        List<String> durs = durations();
        for (int i = 0; i < durs.size(); i++) {
            boolean sel = durs.get(i).equals(s.duration);
            inv.setItem(DUR[i], Items.make(sel ? Material.LIME_CONCRETE : Material.CLOCK,
                    (sel ? "&a▶ " : "&e") + durs.get(i), "&7Kliknij aby wybrac czas"));
        }

        inv.setItem(18, Items.make(Material.OAK_SIGN, "&c&lPOWOD &8➜"));
        List<String> rs = reasons(s.type);
        for (int i = 0; i < rs.size(); i++) {
            boolean sel = rs.get(i).equals(s.reason);
            inv.setItem(RSN[i], Items.make(sel ? Material.LIME_CONCRETE : Material.PAPER,
                    (sel ? "&a▶ " : "&f") + rs.get(i), "&7Kliknij aby wybrac powod"));
        }
        inv.setItem(CANCEL, Items.make(Material.REDSTONE_BLOCK, "&c&lANULUJ", "&7Zamknij bez karania"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Session s)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getInventory()) return;
        if (s.done) return;
        int slot = e.getRawSlot();

        boolean changed = false;
        List<String> durs = durations();
        for (int i = 0; i < DUR.length; i++) {
            if (slot == DUR[i] && i < durs.size()) {
                s.duration = durs.get(i);
                changed = true;
            }
        }
        List<String> rs = reasons(s.type);
        for (int i = 0; i < RSN.length; i++) {
            if (slot == RSN[i] && i < rs.size()) {
                s.reason = rs.get(i);
                changed = true;
            }
        }
        if (slot == CANCEL) {
            s.done = true;
            Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
            return;
        }
        if (!changed) return;

        if (s.duration == null || s.reason == null) {
            render(s);
            return;
        }

        // wybrano powod i czas -> nadaj kare i zamknij GUI
        String perm = s.type == Type.BAN ? "voidcore.ban" : "voidcore.mute";
        if (!p.hasPermission(perm)) {
            plugin.send(p, "no-permission");
            return;
        }
        long dur = TimeUtil.parse(s.duration);
        if (dur == TimeUtil.INVALID) {
            plugin.send(p, "invalid-time");
            return;
        }
        s.done = true;
        OfflinePlayer target = Bukkit.getOfflinePlayer(s.target);
        String reason = s.reason;
        Type type = s.type;
        Bukkit.getScheduler().runTask(plugin, () -> {
            p.closeInventory();
            plugin.punishments().apply(type, p, target, dur, reason);
        });
    }
}
