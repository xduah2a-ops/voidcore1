package pl.voidmc.core.vanish;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VanishManager implements Listener {
    private final VoidCore plugin;
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();

    public VanishManager(VoidCore plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (UUID id : vanished) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                            TextComponent.fromLegacyText(Text.c("&5&lVANISH &7- jestes niewidoczny")));
                }
            }
        }, 40L, 40L);
    }

    public boolean isVanished(Player p) {
        return vanished.contains(p.getUniqueId());
    }

    /** @return true jesli vanish zostal wlaczony. */
    public boolean toggle(Player p) {
        if (vanished.remove(p.getUniqueId())) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (!o.equals(p)) o.showPlayer(plugin, p);
            }
            return false;
        }
        vanished.add(p.getUniqueId());
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (!o.equals(p) && !o.hasPermission("voidcore.vanish.see")) o.hidePlayer(plugin, p);
        }
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player joined = e.getPlayer();
        if (joined.hasPermission("voidcore.vanish.see")) return;
        for (UUID id : vanished) {
            Player v = Bukkit.getPlayer(id);
            if (v != null) joined.hidePlayer(plugin, v);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (vanished.remove(p.getUniqueId())) {
            e.setQuitMessage(null);
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (!o.equals(p)) o.showPlayer(plugin, p);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent e) {
        if (e.getTarget() instanceof Player p && vanished.contains(p.getUniqueId())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && vanished.contains(p.getUniqueId())) {
            e.setCancelled(true);
        }
    }
}
