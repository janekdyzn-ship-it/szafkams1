package pl.szafkams;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {
    private static final Pattern FULL = Pattern.compile("^(\\d+[dhms])+$");
    private static final Pattern PART = Pattern.compile("(\\d+)([dhms])");
    private static final long MAX = 3650L * 86_400_000L;

    private TimeUtil() {
    }

    /** Zwraca czas w ms albo -1 przy błędnym formacie. */
    public static long parse(String input) {
        if (input == null) return -1;
        String s = input.toLowerCase();
        if (!FULL.matcher(s).matches()) return -1;
        Matcher m = PART.matcher(s);
        long total = 0;
        try {
            while (m.find()) {
                long v = Long.parseLong(m.group(1));
                long unit = switch (m.group(2)) {
                    case "d" -> 86_400_000L;
                    case "h" -> 3_600_000L;
                    case "m" -> 60_000L;
                    default -> 1_000L;
                };
                total = Math.addExact(total, Math.multiplyExact(v, unit));
            }
        } catch (ArithmeticException | NumberFormatException e) {
            return -1;
        }
        if (total <= 0 || total > MAX) return -1;
        return total;
    }

    public static String format(long ms) {
        if (ms <= 0) return "0s";
        long s = ms / 1000;
        long d = s / 86400;
        long h = (s % 86400) / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (d == 0 && h == 0) sb.append(sec).append("s");
        String r = sb.toString().trim();
        return r.isEmpty() ? "<1m" : r;
    }
}
