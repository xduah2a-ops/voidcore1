package pl.voidmc.core.events;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Items;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.util.VoidHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EventMenu implements Listener {
    private final VoidCore plugin;

    public EventMenu(VoidCore plugin) {
        this.plugin = plugin;
    }

    public static final class Holder implements VoidHolder {
        final Map<Integer, String> slots = new HashMap<>();
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public void open(Player p) {
        FileConfiguration c = plugin.getConfig();
        int rows = Math.max(1, Math.min(6, c.getInt("events.rows", 3)));
        Holder h = new Holder();
        h.inv = Bukkit.createInventory(h, rows * 9, Text.c(c.getString("events.title", "&5&lEVENTY")));

        if (c.getBoolean("events.filler", true)) {
            ItemStack pane = Items.make(Material.BLACK_STAINED_GLASS_PANE, " ");
            for (int i = 0; i < rows * 9; i++) h.inv.setItem(i, pane);
        }

        ConfigurationSection list = c.getConfigurationSection("events.list");
        if (list != null) {
            for (String id : list.getKeys(false)) {
                ConfigurationSection s = list.getConfigurationSection(id);
                if (s == null) continue;
                int slot = s.getInt("slot", -1);
                if (slot < 0 || slot >= rows * 9) continue;
                Material mat = Material.matchMaterial(s.getString("material", "PAPER"));
                if (mat == null) mat = Material.PAPER;
                boolean on = s.getBoolean("enabled", true);
                List<String> lore = new ArrayList<>(s.getStringList("lore"));
                lore.add("");
                lore.add(on ? c.getString("events.status-on", "&aAktywny") : c.getString("events.status-off", "&cNieaktywny"));
                h.inv.setItem(slot, Items.make(mat, s.getString("name", id), lore));
                h.slots.put(slot, id);
            }
        }
        p.openInventory(h.inv);
    }

    /** @return nowy stan eventu albo null gdy nie istnieje. */
    public Boolean toggle(String id) {
        String path = "events.list." + id;
        if (!plugin.getConfig().isConfigurationSection(path)) return null;
        boolean now = !plugin.getConfig().getBoolean(path + ".enabled", true);
        plugin.getConfig().set(path + ".enabled", now);
        plugin.saveConfig();
        return now;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getInventory()) return;
        String id = h.slots.get(e.getRawSlot());
        if (id == null) return;
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("events.list." + id);
        if (s == null) return;
        if (!s.getBoolean("enabled", true)) {
            plugin.send(p, "events-disabled");
            return;
        }
        List<String> cmds = s.getStringList("commands");
        Bukkit.getScheduler().runTask(plugin, () -> {
            p.closeInventory();
            for (String raw : cmds) {
                String cmd = raw.replace("%player%", p.getName()).trim();
                String low = cmd.toLowerCase();
                if (low.startsWith("console:")) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.substring(8).trim());
                } else if (low.startsWith("player:")) {
                    p.performCommand(cmd.substring(7).trim());
                } else {
                    p.performCommand(cmd);
                }
            }
        });
    }
}
