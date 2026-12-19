package pl.voidmc.core.util;

import org.bukkit.ChatColor;

public final class Text {
    private Text() {}

    public static String c(String s) {
        return s == null ? "" : ChatColor.translateAlternateColorCodes('&', s);
    }
}
