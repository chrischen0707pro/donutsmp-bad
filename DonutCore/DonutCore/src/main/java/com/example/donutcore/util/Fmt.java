package com.example.donutcore.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Fmt {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern AMOUNT = Pattern.compile("^(\\d+(\\.\\d+)?)([kKmMbBtT]?)$");

    private Fmt() {}

    public static Component mm(String s) {
        return MM.deserialize(s);
    }

    /** MiniMessage without the default italic (for item names / lore). */
    public static Component plain(String s) {
        return MM.deserialize("<!italic>" + s);
    }

    /** Parses 1500, 1.5k, 2m, 3b, 1t. Returns -1 when invalid. */
    public static double parseAmount(String raw) {
        Matcher m = AMOUNT.matcher(raw.replace(",", "").trim());
        if (!m.matches()) return -1;
        double v = Double.parseDouble(m.group(1));
        switch (m.group(3).toLowerCase(Locale.ROOT)) {
            case "k" -> v *= 1_000d;
            case "m" -> v *= 1_000_000d;
            case "b" -> v *= 1_000_000_000d;
            case "t" -> v *= 1_000_000_000_000d;
            default -> { }
        }
        if (Double.isInfinite(v) || Double.isNaN(v)) return -1;
        return Math.round(v * 100.0) / 100.0;
    }

    /** 1234 -> 1.23K, 5000000 -> 5M */
    public static String compact(double v) {
        double a = Math.abs(v);
        String s;
        if (a >= 1e12) s = trim(a / 1e12) + "T";
        else if (a >= 1e9) s = trim(a / 1e9) + "B";
        else if (a >= 1e6) s = trim(a / 1e6) + "M";
        else if (a >= 1e3) s = trim(a / 1e3) + "K";
        else s = trim(a);
        return v < 0 ? "-" + s : s;
    }

    public static String full(double v) {
        String s = String.format(Locale.US, "%,.2f", v);
        if (s.endsWith(".00")) s = s.substring(0, s.length() - 3);
        return s;
    }

    public static String duration(long seconds) {
        if (seconds < 0) seconds = 0;
        long d = seconds / 86400, h = (seconds % 86400) / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    private static String trim(double v) {
        String s = String.format(Locale.US, "%.2f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
