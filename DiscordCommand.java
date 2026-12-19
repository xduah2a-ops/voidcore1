package pl.voidmc.core.misc;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

/** /dc - klikalny link do Discorda. */
public final class DiscordCommand implements CommandExecutor {
    private final VoidCore plugin;

    public DiscordCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        String url = plugin.getConfig().getString("discord.link", "https://discord.gg/8gMnqNYuV");
        String head = Text.c("&5&lDISCORD &8» &7Dołącz do nas: ");
        if (s instanceof Player p) {
            TextComponent line = new TextComponent(TextComponent.fromLegacyText(head));
            TextComponent link = new TextComponent(url);
            link.setColor(net.md_5.bungee.api.ChatColor.LIGHT_PURPLE);
            link.setUnderlined(true);
            link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
            line.addExtra(link);
            p.spigot().sendMessage(line);
        } else {
            s.sendMessage(head + url);
        }
        return true;
    }
}
