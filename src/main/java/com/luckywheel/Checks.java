package com.luckywheel;

import java.util.*;
import java.util.regex.*;

final class Checks {
    private static final Pattern SIZE = Pattern.compile("([0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(px|b)?", Pattern.CASE_INSENSITIVE);
    static void require(boolean ok, String reason) {
        if (!ok) throw new IllegalArgumentException(reason);
    }
    static String id(String s) {
        require(s != null && s.matches("[a-zA-Z0-9_-]{1,40}") && !s.equalsIgnoreCase("nearest"), "bad-id");
        return s.toLowerCase(Locale.ROOT);
    }
    static String label(String s) {
        require(s != null && !s.isBlank() && s.length() <= 128 && s.chars().noneMatch(Character::isISOControl), "bad-label");
        return s.trim();
    }
    static double range(double n, double min, double max) {
        require(Double.isFinite(n) && min <= n && n <= max, "bad-number");
        return n;
    }
    static double number(String s, double min, double max) {
        try { return range(Double.parseDouble(s), min, max); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("bad-number"); }
    }
    static int integer(String s, int min, int max) {
        try { return (int) range(Integer.parseInt(s), min, max); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("bad-number"); }
    }
    static double size(String s, boolean thickness) {
        Matcher m = SIZE.matcher(s);
        require(m.matches(), "bad-size");
        double d = Double.parseDouble(m.group(1)) / ("b".equalsIgnoreCase(m.group(2)) ? 1 : 16);
        require(Double.isFinite(d) && d >= (thickness ? 0 : 1.0 / 16), "bad-size");
        return d;
    }
    static String choice(String s, String choices) {
        require(s != null && Arrays.asList(choices.split(" ")).contains(s.toLowerCase(Locale.ROOT)), "bad-choice");
        return s.toLowerCase(Locale.ROOT);
    }
    static boolean bool(String s) { return choice(s,"true false").equals("true"); }
    static double norm(double degrees) {
        double a = degrees % 360;
        return a < 0 ? a + 360 : a;
    }
    static String cut(String s, int limit) {
        if (s.codePointCount(0, s.length()) <= limit) return s;
        return s.substring(0, s.offsetByCodePoints(0, limit - 1)) + "…";
    }
}
