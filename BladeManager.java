package pl.voidmc.core.blade;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Items;
import pl.voidmc.core.util.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Logika "Ostrza" (zmianki): przedmiot, losowanie procentow, zapis na mieczu. */
public final class BladeManager {

    public static final class Range {
        public final int from;
        public final int to;
        public final double chance;

        Range(int from, int to, double chance) {
            this.from = from;
            this.to = to;
            this.chance = chance;
        }
    }

    private final VoidCore plugin;
    private final NamespacedKey itemKey;
    private final NamespacedKey percentKey;

    public BladeManager(VoidCore plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "blade_item");
        this.percentKey = new NamespacedKey(plugin, "blade_percent");
    }

    // ---------- przedmiot "Ostrze" (purple dye) ----------

    public ItemStack createItem(int amount) {
        List<String> lore = plugin.getConfig().getStringList("blade.item-lore");
        ItemStack it = Items.make(Material.PURPLE_DYE, plugin.getConfig().getString("blade.item-name", "&5&lOstrze"), lore);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(itemKey, PersistentDataType.BYTE, (byte) 1);
            it.setItemMeta(meta);
        }
        it.setAmount(Math.max(1, Math.min(64, amount)));
        return it;
    }

    public boolean isBladeItem(ItemStack it) {
        if (it == null || it.getType() != Material.PURPLE_DYE || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(itemKey, PersistentDataType.BYTE);
    }

    public int countItems(Player p) {
        int n = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (isBladeItem(it)) n += it.getAmount();
        }
        return n;
    }

    public boolean consumeItem(Player p) {
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack it = contents[i];
            if (isBladeItem(it)) {
                if (it.getAmount() <= 1) {
                    p.getInventory().setItem(i, null);
                } else {
                    it.setAmount(it.getAmount() - 1);
                    p.getInventory().setItem(i, it);
                }
                return true;
            }
        }
        return false;
    }

    // ---------- miecz ----------

    public static boolean isSword(ItemStack it) {
        return it != null && it.getType().name().endsWith("_SWORD");
    }

    /** Miecz bez zmianki ma 0%. */
    public int getPercentOrZero(ItemStack it) {
        Integer v = getPercent(it);
        return v == null ? 0 : v;
    }

    public Integer getPercent(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(percentKey, PersistentDataType.INTEGER);
    }

    private String lorePrefix() {
        return Text.c("&5Zmianka: ");
    }

    /** Zapisuje procent na mieczu (PDC + linia w lore) i zwraca ten sam ItemStack. */
    public ItemStack applyPercent(ItemStack sword, int pct) {
        ItemMeta meta = sword.getItemMeta();
        if (meta == null) return sword;
        meta.getPersistentDataContainer().set(percentKey, PersistentDataType.INTEGER, pct);
        List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        String prefix = lorePrefix();
        lore.removeIf(l -> l.startsWith(prefix));
        lore.add(prefix + colored(pct));
        meta.setLore(lore);
        sword.setItemMeta(meta);
        return sword;
    }

    public static String colored(int pct) {
        String color = pct == 0 ? "&7" : pct < 0 ? "&c" : pct < 30 ? "&a" : pct < 50 ? "&d" : "&6&l";
        return Text.c(color + (pct > 0 ? "+" : "") + pct + "%");
    }

    // ---------- losowanie ----------

    public List<Range> ranges() {
        List<Range> out = new ArrayList<>();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("blade.ranges");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection r = sec.getConfigurationSection(key);
                if (r == null) continue;
                int from = r.getInt("from");
                int to = r.getInt("to");
                if (to < from) {
                    int t = from;
                    from = to;
                    to = t;
                }
                double chance = r.getDouble("chance");
                if (chance > 0) out.add(new Range(from, to, chance));
            }
        }
        out.sort(Comparator.comparingInt(r -> r.from));
        return out;
    }

    public int roll() {
        List<Range> ranges = ranges();
        if (ranges.isEmpty()) return 0;
        double total = 0;
        for (Range r : ranges) total += r.chance;
        double x = ThreadLocalRandom.current().nextDouble() * total;
        Range pick = ranges.get(ranges.size() - 1);
        double acc = 0;
        for (Range r : ranges) {
            acc += r.chance;
            if (x < acc) {
                pick = r;
                break;
            }
        }
        // wylosowana zmianka nigdy nie jest 0% (0% to stan startowy miecza)
        int v = 0;
        for (int i = 0; i < 20 && v == 0; i++) {
            v = ThreadLocalRandom.current().nextInt(pick.from, pick.to + 1);
        }
        return v == 0 ? 1 : v;
    }

    public static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
