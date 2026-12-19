package pl.voidmc.core.combat;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Antylogout - tag walki, zabicie gracza przy wylogowaniu, blokada komend. */
public final class CombatManager implements Listener {
    private final VoidCore plugin;
    private final Map<UUID, Long> tags = new ConcurrentHashMap<>();
    private final Set<UUID> kicked = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> regionMsg = new ConcurrentHashMap<>();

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

    // ---------- perla resetuje licznik ----------

    private void refresh(Player p) {
        int sec = plugin.getConfig().getInt("combat.seconds", 30);
        tags.put(p.getUniqueId(), System.currentTimeMillis() + sec * 1000L);
        debug(p.getName() + " perla - licznik odnowiony do " + sec + "s");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPearlLaunch(ProjectileLaunchEvent e) {
        if (!plugin.getConfig().getBoolean("combat.pearl-resets", true)) return;
        if (e.getEntity() instanceof EnderPearl pearl && pearl.getShooter() instanceof Player p && isTagged(p)) {
            refresh(p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPearlTeleport(PlayerTeleportEvent e) {
        if (!plugin.getConfig().getBoolean("combat.pearl-resets", true)) return;
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL && isTagged(e.getPlayer())) {
            refresh(e.getPlayer());
        }
    }

    // ---------- blokada wejscia na spawn / regiony WorldGuard ----------

    private List<String> blockedRegions() {
        List<String> out = new ArrayList<>();
        for (String s : plugin.getConfig().getStringList("combat.blocked-regions")) out.add(s.toLowerCase());
        return out;
    }

    private boolean entersBlocked(Location from, Location to) {
        if (!plugin.hasWorldGuard()) return false;
        try {
            List<String> names = blockedRegions();
            return !WorldGuardHook.isBlocked(from, names) && WorldGuardHook.isBlocked(to, names);
        } catch (Throwable t) {
            return false;
        }
    }

    private void regionMessage(Player p) {
        long now = System.currentTimeMillis();
        Long last = regionMsg.get(p.getUniqueId());
        if (last == null || now - last > 1500) {
            regionMsg.put(p.getUniqueId(), now);
            plugin.send(p, "combat-region-blocked");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (tags.isEmpty() || !plugin.hasWorldGuard()) return;
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null) return;
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;
        Player p = e.getPlayer();
        if (!isTagged(p) || p.hasPermission("voidcore.combat.region-bypass")) return;
        if (entersBlocked(from, to)) {
            e.setCancelled(true);
            regionMessage(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegionTeleport(PlayerTeleportEvent e) {
        if (tags.isEmpty() || !plugin.hasWorldGuard()) return;
        Player p = e.getPlayer();
        if (!isTagged(p) || p.hasPermission("voidcore.combat.region-bypass")) return;
        Location to = e.getTo();
        if (to == null) return;
        if (entersBlocked(e.getFrom(), to)) {
            e.setCancelled(true);
            regionMessage(p);
        }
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
