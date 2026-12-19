package pl.voidmc.core.combat;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Sciana z czerwonego szkla przy granicy zablokowanego regionu (spawn).
 * Widoczna TYLKO dla gracza w walce i tylko gdy jest blisko granicy.
 * To sa bloki "na niby" (pakiety) - nic nie zmienia na serwerze.
 */
public final class CombatBarrier {

    private record Pos(int x, int y, int z) {}

    private static final class Shown {
        UUID world;
        final Set<Pos> pos = new HashSet<>();
    }

    private final VoidCore plugin;
    private final Map<UUID, Shown> shown = new HashMap<>();

    public CombatBarrier(VoidCore plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(), 10L, 10L);
    }

    private void tick() {
        shown.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        boolean enabled = plugin.getConfig().getBoolean("combat.barrier.enabled", true) && plugin.hasWorldGuard();
        if (!enabled) {
            for (UUID id : new ArrayList<>(shown.keySet())) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) clear(p);
            }
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            boolean active = plugin.combat().isTagged(p) && !p.hasPermission("voidcore.combat.region-bypass");
            if (active) {
                update(p);
            } else if (shown.containsKey(p.getUniqueId())) {
                clear(p);
            }
        }
    }

    private void update(Player p) {
        FileConfiguration c = plugin.getConfig();
        World w = p.getWorld();
        Location pl = p.getLocation();
        int px = pl.getBlockX();
        int py = pl.getBlockY();
        int pz = pl.getBlockZ();
        int r = Math.max(2, Math.min(12, c.getInt("combat.barrier.radius", 6)));
        int below = Math.max(0, c.getInt("combat.barrier.height-below", 2));
        int above = Math.max(1, c.getInt("combat.barrier.height-above", 4));

        List<String> names = new ArrayList<>();
        for (String s : c.getStringList("combat.blocked-regions")) names.add(s.toLowerCase());

        int n = 2 * r + 3;
        boolean[][] blocked = new boolean[n][n];
        boolean any = false;
        try {
            for (int dx = -r - 1; dx <= r + 1; dx++) {
                for (int dz = -r - 1; dz <= r + 1; dz++) {
                    boolean b = WorldGuardHook.isBlocked(new Location(w, px + dx + 0.5, py, pz + dz + 0.5), names);
                    blocked[dx + r + 1][dz + r + 1] = b;
                    if (b) any = true;
                }
            }
        } catch (Throwable t) {
            clear(p);
            return;
        }

        Set<Pos> now = new HashSet<>();
        // gracz w srodku regionu -> bez sciany; brak regionu w poblizu -> bez sciany
        if (any && !blocked[r + 1][r + 1]) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    int i = dx + r + 1;
                    int j = dz + r + 1;
                    if (blocked[i][j]) continue;
                    boolean edge = blocked[i + 1][j] || blocked[i - 1][j] || blocked[i][j + 1] || blocked[i][j - 1];
                    if (!edge) continue;
                    for (int y = py - below; y <= py + above; y++) {
                        Block b = w.getBlockAt(px + dx, y, pz + dz);
                        if (b.getType().isAir()) now.add(new Pos(px + dx, y, pz + dz));
                    }
                }
            }
        }

        Shown s = shown.computeIfAbsent(p.getUniqueId(), k -> new Shown());
        if (s.world != null && !s.world.equals(w.getUID())) s.pos.clear();
        s.world = w.getUID();

        for (Pos old : new ArrayList<>(s.pos)) {
            if (!now.contains(old)) {
                p.sendBlockChange(new Location(w, old.x(), old.y(), old.z()),
                        w.getBlockAt(old.x(), old.y(), old.z()).getBlockData());
                s.pos.remove(old);
            }
        }
        if (!now.isEmpty()) {
            BlockData glass = Bukkit.createBlockData(material());
            for (Pos nw : now) {
                if (s.pos.add(nw)) {
                    p.sendBlockChange(new Location(w, nw.x(), nw.y(), nw.z()), glass);
                }
            }
        }
        if (s.pos.isEmpty()) shown.remove(p.getUniqueId());
    }

    private Material material() {
        Material m = Material.matchMaterial(plugin.getConfig().getString("combat.barrier.material", "RED_STAINED_GLASS"));
        return (m == null || !m.isBlock()) ? Material.RED_STAINED_GLASS : m;
    }

    private void clear(Player p) {
        Shown s = shown.remove(p.getUniqueId());
        if (s == null) return;
        World w = p.getWorld();
        if (!w.getUID().equals(s.world)) return;
        for (Pos pos : s.pos) {
            p.sendBlockChange(new Location(w, pos.x(), pos.y(), pos.z()),
                    w.getBlockAt(pos.x(), pos.y(), pos.z()).getBlockData());
        }
    }
}
