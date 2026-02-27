package com.example.primer3;

public final class TimeUtils {
    private TimeUtils() { }
    public static int parseTimeToMinutes(String hhmm) {
        if (hhmm == null) throw new IllegalArgumentException("time string is null");
        String[] parts = hhmm.trim().split(":");
        if (parts.length < 2) throw new IllegalArgumentException("invalid time format: " + hhmm);
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        h = ((h % 24) + 24) % 24;
        m = ((m % 60) + 60) % 60;
        return h * 60 + m;
    }
    public static int signedMinutesDiff(String scheduledHhMm, String actualHhMm) {
        int s = parseTimeToMinutes(scheduledHhMm);
        int a = parseTimeToMinutes(actualHhMm);
        int delta = (a - s + 1440) % 1440;
        if (delta <= 720) return delta;
        return delta - 1440;
    }
}
