package pl.voidmc.core.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {
    public static final long PERM = -1L;
    public static final long INVALID = -2L;
    private static final Pattern P = Pattern.compile("(\\d+)([smhdw])");

    private TimeUtil() {}

    /** Zwraca czas w ms, -1 dla perm, -2 dla blednego formatu. Np. 30m, 1h, 7d, 1d12h. */
    public static long parse(String in) {
        if (in == null) return INVALID;
        String s = in.toLowerCase(Locale.ROOT).trim();
        if (s.equals("perm") || s.equals("perma") || s.equals("permanent") || s.equals("na_zawsze")) {
            return PERM;
        }
        Matcher m = P.matcher(s);
        long total = 0;
        int end = 0;
        try {
            while (m.find()) {
                if (m.start() != end) return INVALID;
                end = m.end();
                long v = Long.parseLong(m.group(1));
                long unit = switch (m.group(2).charAt(0)) {
                    case 's' -> 1000L;
                    case 'm' -> 60_000L;
                    case 'h' -> 3_600_000L;
                    case 'd' -> 86_400_000L;
                    default -> 604_800_000L;
                };
                total += v * unit;
            }
        } catch (NumberFormatException ex) {
            return INVALID;
        }
        if (end != s.length() || total <= 0) return INVALID;
        return total;
    }

    public static String format(long ms) {
        if (ms < 0) ms = 0;
        long sec = ms / 1000;
        long d = sec / 86400;
        long h = (sec % 86400) / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (s > 0 || sb.length() == 0) sb.append(s).append("s");
        return sb.toString().trim();
    }
}
