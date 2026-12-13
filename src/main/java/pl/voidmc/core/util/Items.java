package pl.voidmc.core.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class Items {
    private Items() {}

    public static ItemStack make(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.c(name));
            if (lore != null) {
                List<String> l = new ArrayList<>();
                for (String s : lore) l.add(Text.c(s));
                meta.setLore(l);
            }
            meta.addItemFlags(ItemFlag.values());
            it.setItemMeta(meta);
        }
        return it;
    }

    public static ItemStack make(Material mat, String name, String... lore) {
        return make(mat, name, List.of(lore));
    }
}
