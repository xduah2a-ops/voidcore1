package pl.voidmc.core.check;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.punish.Punishment;
import pl.voidmc.core.util.TimeUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** /sprawdz - teleport gracza na miejsce sprawdzania, zamrozenie, wylaczony antylogut. */
public final class CheckManager implements Listener {

    private static final class Session {
        final UUID staff;
        final UUID target;
        final String targetName;
        final Location targetBack;
        final Location staffBack;

        Session(UUID staff, UUID target, String targetName, Location targetBack, Location staffBack) {
            this.staff = staff;
            this.target = target;
            this.targetName = targetName;
            this.targetBack = targetBack;
            this.staffBack = staffBack;
        }
    }

    private final VoidCore plugin;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public CheckManager(VoidCore plugin) {
        this.plugin = plugin;
    }

    public boolean isChecked(Player p) {
        return sessions.containsKey(p.getUniqueId());
    }

    public List<String> checkedNames() {
        List<String> out = new ArrayList<>();
        for (Session s : sessions.values()) out.add(s.targetName);
        return out;
    }

    public Location checkLocation() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("check.location-set", false)) return null;
        World w = Bukkit.getWorld(c.getString("check.world", "world"));
        if (w == null) return null;
        return new Location(w, c.getDouble("check.x"), c.getDouble("check.y"), c.getDouble("check.z"),
                (float) c.getDouble("check.yaw"), (float) c.getDouble("check.pitch"));
    }

    public void start(Player staff, Player target) {
        if (target.equals(staff)) {
            plugin.send(staff, "check-self");
            return;
        }
        if (target.hasPermission("voidcore.exempt")) {
            plugin.send(staff, "exempt");
            return;
        }
        if (isChecked(target)) {
            plugin.send(staff, "check-already");
            return;
        }
        Location loc = checkLocation();
        if (loc == null) {
            plugin.send(staff, "check-no-location");
            return;
        }
        Session s = new Session(staff.getUniqueId(), target.getUniqueId(), target.getName(),
                target.getLocation(), staff.getLocation());
        sessions.put(target.getUniqueId(), s);

        // ignorujemy walke - zdejmujemy tag, antylogut nie dziala na sprawdzanego
        plugin.combat().clear(target);

        target.teleport(loc);
        if (plugin.getConfig().getBoolean("check.teleport-staff", true)) {
            staff.teleport(loc);
        }
        plugin.send(staff, "check-started-staff", "%player%", target.getName());
        plugin.send(target, "check-started-target");
    }

    public void end(CommandSender who, String name) {
        Session found = null;
        for (Session s : sessions.values()) {
            if (s.targetName.equalsIgnoreCase(name)) {
                found = s;
                break;
            }
        }
        if (found == null) {
            plugin.send(who, "check-not-checked");
            return;
        }
        sessions.remove(found.target);
        Player t = Bukkit.getPlayer(found.target);
        if (t != null) {
            if (found.targetBack.getWorld() != null) t.teleport(found.targetBack);
            plugin.send(t, "check-ended-target");
        }
        if (plugin.getConfig().getBoolean("check.teleport-staff", true)) {
            Player st = Bukkit.getPlayer(found.staff);
            if (st != null && found.staffBack.getWorld() != null) st.teleport(found.staffBack);
        }
        plugin.send(who, "check-ended-staff", "%player%", found.targetName);
    }

    // ---------- zdarzenia ----------

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Session s = sessions.remove(e.getPlayer().getUniqueId());
        if (s == null) return;
        String msg = plugin.prefix() + plugin.raw("check-logout", "%player%", s.targetName);
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (o.hasPermission("voidcore.check")) o.sendMessage(msg);
        }
        FileConfiguration c = plugin.getConfig();
        if (c.getBoolean("check.logout-ban.enabled", false)) {
            long dur = TimeUtil.parse(c.getString("check.logout-ban.duration", "perm"));
            if (dur == TimeUtil.INVALID) dur = TimeUtil.PERM;
            final long duration = dur;
            final String reason = c.getString("check.logout-ban.reason", "Wylogowanie podczas sprawdzania");
            final UUID id = s.target;
            Bukkit.getScheduler().runTask(plugin, () -> plugin.punishments().apply(
                    Punishment.Type.BAN, Bukkit.getConsoleSender(), Bukkit.getOfflinePlayer(id), duration, reason));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (sessions.isEmpty() || !sessions.containsKey(e.getPlayer().getUniqueId())) return;
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null) return;
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;
        Location fixed = from.clone();
        fixed.setYaw(to.getYaw());
        fixed.setPitch(to.getPitch());
        e.setTo(fixed);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (isChecked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (isChecked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (isChecked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (isChecked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && isChecked(p)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && isChecked(p)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageBy(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p && isChecked(p)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!isChecked(p)) return;
        String label = e.getMessage().substring(1).toLowerCase().split(" ")[0];
        if (label.contains(":")) label = label.substring(label.indexOf(':') + 1);
        if (plugin.getConfig().getStringList("check.allowed-commands").contains(label)) return;
        e.setCancelled(true);
        plugin.send(p, "check-command-blocked");
    }
}
