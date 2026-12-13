package pl.voidmc.core.punish;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.punish.Punishment.Type;
import pl.voidmc.core.util.Text;
import pl.voidmc.core.util.TimeUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PunishmentManager {
    private final VoidCore plugin;
    private final File file;
    private final Map<UUID, Punishment> bans = new ConcurrentHashMap<>();
    private final Map<UUID, Punishment> mutes = new ConcurrentHashMap<>();

    public PunishmentManager(VoidCore plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "punishments.yml");
    }

    private Map<UUID, Punishment> map(Type t) {
        return t == Type.BAN ? bans : mutes;
    }

    public void load() {
        bans.clear();
        mutes.clear();
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (Type t : Type.values()) {
            ConfigurationSection sec = cfg.getConfigurationSection(t.name().toLowerCase());
            if (sec == null) continue;
            for (String key : sec.getKeys(false)) {
                ConfigurationSection s = sec.getConfigurationSection(key);
                if (s == null) continue;
                try {
                    UUID id = UUID.fromString(key);
                    Punishment p = new Punishment(t, id, s.getString("name", "?"), s.getString("admin", "?"),
                            s.getString("reason", "-"), s.getLong("created"), s.getLong("expires", -1));
                    if (!p.isExpired()) map(t).put(id, p);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Type t : Type.values()) {
            for (Punishment p : map(t).values()) {
                String base = t.name().toLowerCase() + "." + p.uuid;
                cfg.set(base + ".name", p.name);
                cfg.set(base + ".admin", p.admin);
                cfg.set(base + ".reason", p.reason);
                cfg.set(base + ".created", p.created);
                cfg.set(base + ".expires", p.expires);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Nie mozna zapisac punishments.yml: " + e.getMessage());
        }
    }

    /** Zwraca aktywna kare lub null (wygasle usuwa). */
    public Punishment get(Type type, UUID uuid) {
        Punishment p = map(type).get(uuid);
        if (p == null) return null;
        if (p.isExpired()) {
            map(type).remove(uuid);
            save();
            return null;
        }
        return p;
    }

    public List<Punishment> list(Type type) {
        List<Punishment> out = new ArrayList<>();
        boolean removed = false;
        for (Punishment p : new ArrayList<>(map(type).values())) {
            if (p.isExpired()) {
                map(type).remove(p.uuid);
                removed = true;
            } else {
                out.add(p);
            }
        }
        if (removed) save();
        out.sort(Comparator.comparingLong((Punishment p) -> p.created).reversed());
        return out;
    }

    public String remainingText(Punishment p) {
        return p.isPermanent() ? plugin.raw("permanent") : TimeUtil.format(p.remaining());
    }

    public String banScreen(Punishment p) {
        List<String> lines = plugin.getConfig().getStringList("ban-screen");
        String joined = String.join("\n", lines)
                .replace("%reason%", p.reason)
                .replace("%admin%", p.admin)
                .replace("%time%", remainingText(p));
        return Text.c(joined);
    }

    public void apply(Type type, CommandSender admin, OfflinePlayer target, long duration, String reason) {
        UUID id = target.getUniqueId();
        String name = target.getName() != null ? target.getName() : "?";
        Player online = target.getPlayer();
        if (online != null && online.hasPermission("voidcore.exempt")) {
            plugin.send(admin, "exempt");
            return;
        }
        if (get(type, id) != null) {
            plugin.send(admin, type == Type.BAN ? "already-banned" : "already-muted");
            return;
        }
        long now = System.currentTimeMillis();
        Punishment p = new Punishment(type, id, name, admin.getName(), reason, now, duration < 0 ? -1 : now + duration);
        map(type).put(id, p);
        save();

        String time = remainingText(p);
        Bukkit.broadcastMessage(plugin.prefix() + plugin.raw(type == Type.BAN ? "ban-broadcast" : "mute-broadcast",
                "%player%", name, "%admin%", admin.getName(), "%time%", time, "%reason%", reason));

        if (online != null) {
            if (type == Type.BAN) {
                online.kickPlayer(banScreen(p));
            } else {
                online.sendMessage(plugin.prefix() + plugin.raw("you-muted",
                        "%admin%", admin.getName(), "%time%", time, "%reason%", reason));
            }
        }
    }

    public boolean lift(Type type, CommandSender admin, UUID id) {
        Punishment p = get(type, id);
        if (p == null) return false;
        map(type).remove(id);
        save();
        Bukkit.broadcastMessage(plugin.prefix() + plugin.raw(type == Type.BAN ? "unban-broadcast" : "unmute-broadcast",
                "%player%", p.name, "%admin%", admin.getName()));
        if (type == Type.MUTE) {
            Player online = Bukkit.getPlayer(id);
            if (online != null) online.sendMessage(plugin.prefix() + plugin.raw("you-unmuted"));
        }
        return true;
    }
}
