package pl.voidmc.core.misc;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import pl.voidmc.core.VoidCore;
import pl.voidmc.core.util.Text;

import java.util.ArrayList;
import java.util.List;

/** /pomoc - komendy dostepne dla gracza; /pomoc uprawnienia - lista jego uprawnien VoidCore. */
public final class HelpCommand implements CommandExecutor, TabCompleter {

    private record Entry(String usage, String desc, String perm) {}

    private static final List<Entry> COMMANDS = List.of(
            new Entry("/pomoc", "Ta lista komend", null),
            new Entry("/pomoc uprawnienia", "Twoje uprawnienia VoidCore", null),
            new Entry("/dc", "Link do naszego Discorda", null),
            new Entry("/eventy", "Menu eventów", null),
            new Entry("/vanish", "Włącz/wyłącz niewidzialność", "voidcore.vanish"),
            new Entry("/voidban <gracz> [czas] [powód]", "Banowanie (GUI)", "voidcore.ban"),
            new Entry("/voidbans", "Lista banów (GUI)", "voidcore.unban"),
            new Entry("/voidunban <gracz>", "Odbanowanie", "voidcore.unban"),
            new Entry("/voidmute <gracz> [czas] [powód]", "Wyciszanie (GUI)", "voidcore.mute"),
            new Entry("/voidmutes", "Lista mute (GUI)", "voidcore.unmute"),
            new Entry("/voidunmute <gracz>", "Odciszenie", "voidcore.unmute"),
            new Entry("/sprawdz <gracz>", "Sprawdzanie gracza", "voidcore.check"),
            new Entry("/keyall", "Klucze dla wszystkich", "voidcore.keyall"),
            new Entry("/ostrze give [gracz] [ilość]", "Daj przedmiot Ostrze", "voidcore.blade.give"),
            new Entry("/ostrze set <procent>", "Ustaw zmiankę na mieczu", "voidcore.blade.set"),
            new Entry("/eventy toggle <id>", "Włącz/wyłącz event", "voidcore.events.admin"),
            new Entry("/voidcore reload|setspawn|setcheck", "Administracja pluginem", "voidcore.admin")
    );

    private record Perm(String node, String desc) {}

    private static final List<Perm> PERMS = List.of(
            new Perm("voidcore.vanish", "używanie /vanish"),
            new Perm("voidcore.vanish.see", "widzisz graczy w vanishu"),
            new Perm("voidcore.ban", "banowanie"),
            new Perm("voidcore.unban", "odbanowanie i lista banów"),
            new Perm("voidcore.mute", "wyciszanie"),
            new Perm("voidcore.unmute", "odciszanie i lista mute"),
            new Perm("voidcore.exempt", "nie można Cię ukarać"),
            new Perm("voidcore.check", "sprawdzanie graczy"),
            new Perm("voidcore.keyall", "komenda /keyall"),
            new Perm("voidcore.blade.give", "dawanie przedmiotu Ostrze"),
            new Perm("voidcore.blade.set", "ustawianie zmianki na mieczu"),
            new Perm("voidcore.events.admin", "zarządzanie eventami"),
            new Perm("voidcore.admin", "administracja pluginem"),
            new Perm("voidcore.combat.bypass", "omijanie antylogutu"),
            new Perm("voidcore.combat.region-bypass", "wchodzenie na spawn w walce"),
            new Perm("voidcore.end.bypass", "wchodzenie do Endu"),
            new Perm("voidcore.debris.bypass", "kopanie Ancient Debris")
    );

    private final VoidCore plugin;

    public HelpCommand(VoidCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (a.length > 0 && (a[0].equalsIgnoreCase("uprawnienia") || a[0].equalsIgnoreCase("perms"))) {
            s.sendMessage(Text.c("&5&lVOIDMC &8» &7Twoje uprawnienia:"));
            for (Perm p : PERMS) {
                boolean has = s.hasPermission(p.node());
                s.sendMessage(Text.c((has ? " &a✔ &f" : " &c✖ &8") + p.node() + " &8- &7" + p.desc()));
            }
            return true;
        }
        s.sendMessage(Text.c("&5&lVOIDMC &8» &7Twoje komendy:"));
        for (Entry e : COMMANDS) {
            if (e.perm() == null || s.hasPermission(e.perm())) {
                s.sendMessage(Text.c(" &d" + e.usage() + " &8- &7" + e.desc()));
            }
        }
        s.sendMessage(Text.c("&7Uprawnienia: &f/pomoc uprawnienia"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1 && "uprawnienia".startsWith(a[0].toLowerCase())) out.add("uprawnienia");
        return out;
    }
}
