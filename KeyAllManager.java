package pl.voidmc.core.keyall;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

public final class KeyAllManager {
    private final VoidCore plugin;
    private final File dataFile;
    private YamlConfiguration data;
    private ZoneId zone = ZoneId.of("Europe/Warsaw");
    private String lastRunKey = "";

    public KeyAllManager(VoidCore plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
        this.data = YamlConfiguration.loadConfiguration(dataFile);
        reloadZone();
    }

    public void reloadZone() {
        try {
            zone = ZoneId.of(plugin.getConfig().getString("keyall.timezone", "Europe/Warsaw"));
        } catch (Exception e) {
            zone = ZoneId.of("Europe/Warsaw");
            plugin.getLogger().warning("Zla strefa czasowa w keyall.timezone - uzywam Europe/Warsaw");
        }
    }

    public void start() {
        // sprawdzaj co 10 sekund (200 ticków)
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 200L, 200L);
    }

    public void save() {
        try {
            plugin.getDataFolder().mkdirs();
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Nie mozna zapisac data.yml: " + e.getMessage());
        }
    }

    private void tick() {
        FileConfiguration c = plugin.getConfig();
        if (!c.getBoolean("keyall.auto.enabled", true)) return;

        ZonedDateTime now = ZonedDateTime.now(zone);
        List<Integer> minutes = c.getIntegerList("keyall.auto.minutes");
        if (minutes.isEmpty()) minutes = List.of(0);
        if (!minutes.contains(now.getMinute())) return;
        List<Integer> hours = c.getIntegerList("keyall.auto.hours");
        if (!hours.isEmpty() && !hours.contains(now.getHour())) return;

        String key = now.toLocalDate() + " " + now.getHour() + ":" + now.getMinute();
        if (key.equals(lastRunKey)) return;
        lastRunKey = key;

        runNormal();

        if (c.getBoolean("keyall.legendary.enabled", true)
                && now.getHour() >= c.getInt("keyall.legendary.after-hour", 20)) {
            DayOfWeek d = now.getDayOfWeek();
            boolean weekend = d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
            if (!c.getBoolean("keyall.legendary.weekend-only", true) || weekend) {
                String today = now.toLocalDate().toString();
                boolean already = c.getBoolean("keyall.legendary.once-per-day", true)
                        && today.equals(data.getString("last-legendary", ""));
                if (!already) {
                    data.set("last-legendary", today);
                    save();
                    runLegendary();
                }
            }
        }
    }

    /** Zwykly keyall (rzadka + epicka) - uzywany tez przez /keyall. */
    public void runNormal() {
        run(plugin.getConfig().getStringList("keyall.commands"),
                plugin.getConfig().getStringList("keyall.broadcast"));
    }

    public void runLegendary() {
        run(plugin.getConfig().getStringList("keyall.legendary.commands"),
                plugin.getConfig().getStringList("keyall.legendary.broadcast"));
    }

    private void run(List<String> commands, List<String> broadcast) {
        for (String cmd : commands) {
            String c = cmd.startsWith("/") ? cmd.substring(1) : cmd;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c);
        }
        for (String line : broadcast) {
            Bukkit.broadcastMessage(Text.c(line));
        }
    }
}
