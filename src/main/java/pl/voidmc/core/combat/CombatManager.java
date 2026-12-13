package pl.voidmc.core.combat;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Antylogout - tag walki, zabicie gracza przy wylogowaniu, blokada komend. */
public final class CombatManager implements Listener {
    private final VoidCore plugin;
    private final Map<UUID, Long> tags = new ConcurrentHashMap<>();
    private final Set<UUID> kicked = ConcurrentHashMap.newKeySet();

    public CombatManager(VoidCore plugin) {
        this.plugin = plugin;
    }

    private void debug(String msg) {
        if (plugin.getConfig().getBoolean("combat.debug", false)) {
            plugin.getLogger().info("[Combat] " + msg);
        }
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<UUID, Long>> it = tags.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Long> en = it.next();
                Player p = Bukkit.getPlayer(en.getKey());
                if (p == null) {
                    it.remove();
                    continue;
                }
                if (now >= en.getValue()) {
                    it.remove();
                    p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                            TextComponent.fromLegacyText(plugin.raw("combat-end")));
                    continue;
                }
                long left = (en.getValue() - now + 999) / 1000;
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        TextComponent.fromLegacyText(Text.c("&c&lWALKA &8» &7Pozostalo: &f" + left + "s")));
            }
        }, 10L, 10L);
    }

    public boolean isTagged(Player p) {
        Long until = tags.get(p.getUniqueId());
        return until != null && System.currentTimeMillis() < until;
    }

    public void clear(Player p) {
        tags.remove(p.getUniqueId());
    }

    /** Domyslnie NIKT nie omija antylogutu (ani OP, ani * w LuckPerms). */
    private boolean bypass(Player p) {
        String perm = plugin.getConfig().getString("combat.bypass-permission", "");
        return perm != null && !perm.isEmpty() && p.hasPermission(perm);
    }

    private void tag(Player p) {
        if (bypass(p)) {
            debug(p.getName() + " ma bypass - pomijam");
            return;
        }
        if (plugin.check().isChecked(p)) return;
        int sec = plugin.getConfig().getInt("combat.seconds", 15);
        boolean was = isTagged(p);
        tags.put(p.getUniqueId(), System.currentTimeMillis() + sec * 1000L);
        debug(p.getName() + " otagowany na " + sec + "s");
        if (!was) p.sendMessage(plugin.prefix() + plugin.raw("combat-start", "%time%", String.valueOf(sec)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player damager = null;
        if (e.getDamager() instanceof Player p) {
            damager = p;
        } else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player p) {
            damager = p;
        }
        if (damager == null || damager.equals(victim)) return;
        tag(victim);
        tag(damager);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent e) {
        // timeout / zerwane polaczenie = ucieczka z walki, wiec NIE traktujemy jako kick admina
        String r = e.getReason();
        if (r != null && r.toLowerCase().contains("time")) return;
        kicked.add(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        boolean wasKicked = kicked.remove(p.getUniqueId());
        boolean tagged = isTagged(p);
        tags.remove(p.getUniqueId());
        debug(p.getName() + " wyszedl: tagged=" + tagged + " kicked=" + wasKicked + " dead=" + p.isDead());
        if (!tagged || wasKicked || p.isDead() || plugin.check().isChecked(p)) return;

        p.setHealth(0.0);
        if (!p.isDead()) {
            // awaryjnie: wyrzuc przedmioty recznie
            Location loc = p.getLocation();
            for (ItemStack it : p.getInventory().getContents()) {
                if (it != null && it.getType() != Material.AIR) {
                    loc.getWorld().dropItemNaturally(loc, it);
                }
            }
            p.getInventory().clear();
        }
        Bukkit.broadcastMessage(plugin.prefix() + plugin.raw("combat-logout", "%player%", p.getName()));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        tags.remove(e.getEntity().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!isTagged(p)) return;
        String label = e.getMessage().substring(1).toLowerCase().split(" ")[0];
        if (label.contains(":")) label = label.substring(label.indexOf(':') + 1);
        if (plugin.getConfig().getStringList("combat.allowed-commands").contains(label)) return;
        e.setCancelled(true);
        plugin.send(p, "combat-command");
    }
}
