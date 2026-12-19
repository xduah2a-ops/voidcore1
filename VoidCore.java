package pl.voidmc.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import pl.voidmc.core.blade.BladeCommand;
import pl.voidmc.core.blade.BladeGui;
import pl.voidmc.core.blade.BladeListener;
import pl.voidmc.core.blade.BladeManager;
import pl.voidmc.core.check.CheckCommand;
import pl.voidmc.core.check.CheckManager;
import pl.voidmc.core.combat.CombatBarrier;
import pl.voidmc.core.combat.CombatManager;
import pl.voidmc.core.combat.WorldGuardHook;
import pl.voidmc.core.events.EventMenu;
import pl.voidmc.core.events.EventsCommand;
import pl.voidmc.core.keyall.KeyAllCommand;
import pl.voidmc.core.keyall.KeyAllManager;
import pl.voidmc.core.misc.DiscordCommand;
import pl.voidmc.core.misc.HelpCommand;
import pl.voidmc.core.punish.PunishCommands;
import pl.voidmc.core.punish.PunishGui;
import pl.voidmc.core.punish.PunishListGui;
import pl.voidmc.core.punish.PunishListener;
import pl.voidmc.core.punish.PunishmentManager;
import pl.voidmc.core.util.GuiProtectListener;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.vanish.VanishCommand;
import pl.voidmc.core.vanish.VanishManager;
import pl.voidmc.core.world.DebrisListener;
import pl.voidmc.core.world.EndListener;

import java.util.List;

public final class VoidCore extends JavaPlugin {

    private PunishmentManager punishments;
    private PunishGui punishGui;
    private PunishListGui listGui;
    private VanishManager vanish;
    private CombatManager combat;
    private KeyAllManager keyAll;
    private EventMenu eventMenu;
    private CheckManager check;
    private boolean wgEnabled;
    private BladeManager blades;
    private BladeGui bladeGui;

    @Override
    public void onLoad() {
        if (getServer().getPluginManager().getPlugin("WorldGuard") != null) {
            try {
                WorldGuardHook.registerFlag(this);
            } catch (Throwable t) {
                getLogger().warning("Nie udalo sie zarejestrowac flagi WorldGuard: " + t);
            }
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        wgEnabled = getServer().getPluginManager().isPluginEnabled("WorldGuard");
        getLogger().info(wgEnabled ? "WorldGuard wykryty - blokada regionow w walce aktywna."
                : "Brak WorldGuard - blokada regionow w walce wylaczona.");

        punishments = new PunishmentManager(this);
        punishments.load();
        punishGui = new PunishGui(this);
        listGui = new PunishListGui(this);
        vanish = new VanishManager(this);
        combat = new CombatManager(this);
        keyAll = new KeyAllManager(this);
        eventMenu = new EventMenu(this);
        check = new CheckManager(this);
        blades = new BladeManager(this);
        bladeGui = new BladeGui(this);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new GuiProtectListener(), this);
        pm.registerEvents(new PunishListener(this), this);
        pm.registerEvents(punishGui, this);
        pm.registerEvents(listGui, this);
        pm.registerEvents(vanish, this);
        pm.registerEvents(combat, this);
        pm.registerEvents(check, this);
        pm.registerEvents(bladeGui, this);
        pm.registerEvents(new BladeListener(this), this);
        pm.registerEvents(eventMenu, this);
        pm.registerEvents(new EndListener(this), this);
        pm.registerEvents(new DebrisListener(this), this);

        PunishCommands pc = new PunishCommands(this);
        for (String c : List.of("voidban", "voidunban", "voidbans", "voidmute", "voidunmute", "voidmutes")) {
            reg(c, pc);
        }
        reg("vanish", new VanishCommand(this));
        reg("keyall", new KeyAllCommand(this));
        reg("eventy", new EventsCommand(this));
        reg("sprawdz", new CheckCommand(this));
        reg("ostrze", new BladeCommand(this));
        reg("dc", new DiscordCommand(this));
        reg("pomoc", new HelpCommand(this));
        reg("voidcore", new CoreCommand(this));

        vanish.start();
        combat.start();
        new CombatBarrier(this).start();
        keyAll.start();
        getLogger().info("VoidCore wlaczony - voidmc.pl");
    }

    @Override
    public void onDisable() {
        if (punishments != null) punishments.save();
        if (keyAll != null) keyAll.save();
    }

    private void reg(String name, CommandExecutor ex) {
        PluginCommand pc = getCommand(name);
        if (pc == null) return;
        pc.setExecutor(ex);
        if (ex instanceof TabCompleter tc) pc.setTabCompleter(tc);
    }

    public void reload() {
        reloadConfig();
        keyAll.reloadZone();
    }

    /** Wiadomosc z config.yml bez prefixu. Podstawienia: pary "%klucz%", "wartosc". */
    public String raw(String key, String... kv) {
        String s = getConfig().getString("messages." + key);
        if (s == null) s = "&cBrak wiadomosci: " + key;
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace(kv[i], kv[i + 1]);
        }
        return Text.c(s);
    }

    public String prefix() {
        return Text.c(getConfig().getString("prefix", ""));
    }

    public void send(CommandSender to, String key, String... kv) {
        to.sendMessage(prefix() + raw(key, kv));
    }

    public Location getSpawn() {
        FileConfiguration c = getConfig();
        if (c.getBoolean("spawn.custom.enabled", false)) {
            World w = Bukkit.getWorld(c.getString("spawn.custom.world", "world"));
            if (w != null) {
                return new Location(w, c.getDouble("spawn.custom.x"), c.getDouble("spawn.custom.y"),
                        c.getDouble("spawn.custom.z"), (float) c.getDouble("spawn.custom.yaw"),
                        (float) c.getDouble("spawn.custom.pitch"));
            }
        }
        String wn = c.getString("spawn.world", "");
        World w = (wn == null || wn.isEmpty()) ? null : Bukkit.getWorld(wn);
        if (w == null) w = Bukkit.getWorlds().get(0);
        return w.getSpawnLocation();
    }

    public PunishmentManager punishments() { return punishments; }
    public PunishGui punishGui() { return punishGui; }
    public PunishListGui listGui() { return listGui; }
    public VanishManager vanish() { return vanish; }
    public CombatManager combat() { return combat; }
    public boolean hasWorldGuard() { return wgEnabled; }
    public CheckManager check() { return check; }
    public BladeManager blades() { return blades; }
    public BladeGui bladeGui() { return bladeGui; }
    public KeyAllManager keyAll() { return keyAll; }
    public EventMenu eventMenu() { return eventMenu; }
}
