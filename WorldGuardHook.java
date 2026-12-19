package pl.voidmc.core.combat;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import pl.voidmc.core.VoidCore;

import java.util.List;

/**
 * Integracja z WorldGuard. Klasa jest uzywana TYLKO gdy WorldGuard jest na serwerze.
 * Flaga: voidcore-combat-block  (/rg flag spawn voidcore-combat-block deny)
 */
public final class WorldGuardHook {
    public static final String FLAG_NAME = "voidcore-combat-block";
    private static StateFlag flag;

    private WorldGuardHook() {}

    /** Wolac w onLoad() pluginu (flagi rejestruje sie przed startem WorldGuard). */
    public static void registerFlag(VoidCore plugin) {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        try {
            StateFlag f = new StateFlag(FLAG_NAME, false);
            registry.register(f);
            flag = f;
        } catch (FlagConflictException ex) {
            Flag<?> existing = registry.get(FLAG_NAME);
            if (existing instanceof StateFlag sf) flag = sf;
        }
        plugin.getLogger().info("Zarejestrowano flage WorldGuard: " + FLAG_NAME);
    }

    /** Czy lokalizacja lezy w regionie z flaga deny lub na liscie blocked-regions. */
    public static boolean isBlocked(Location loc, List<String> blockedRegionIds) {
        if (loc == null || loc.getWorld() == null) return false;
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        ApplicableRegionSet set = query.getApplicableRegions(BukkitAdapter.adapt(loc));
        if (flag != null && set.queryState(null, flag) == StateFlag.State.DENY) return true;
        for (ProtectedRegion r : set.getRegions()) {
            if (blockedRegionIds.contains(r.getId().toLowerCase())) return true;
        }
        return false;
    }
}
