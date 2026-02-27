package com.example.primer3;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.annotation.Nullable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReminderScheduler {

    private static final String TAG = "ReminderScheduler";
    private static final String PREFS = "RemindersPrefs";
    private static final String KEY_IN_TS = "reminder_in_ts";
    private static final String KEY_OUT_TS = "reminder_out_ts";
    private static final String KEY_EMP = "reminder_emp";
    private static final String CHANNEL = "clock_channel";
    private static final long THIRTY_MIN_MS = 30L * 60L * 1000L;

    public static void scheduleReminders(Context context, String schedule, @Nullable String daysOff, String employeeId) {
        try {
            cancelExistingReminders(context, employeeId);

            LocalTime[] times = parseScheduleToTimes(schedule);
            if (times == null) {
                Log.w(TAG, "Unable to parse schedule: " + schedule);
                return;
            }
            LocalTime start = times[0];
            LocalTime end = times[1];

            Set<Integer> daysOffSet = parseDaysOff(daysOff);

            ZoneId zone = ZoneId.of("Asia/Manila");
            ZonedDateTime now = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone);

            ZonedDateTime targetStartZdt = null;
            ZonedDateTime targetEndZdt = null;

            for (int i = 0; i < 14; i++) {
                LocalDate candidateDate = now.toLocalDate().plusDays(i);
                int dow = candidateDate.getDayOfWeek().getValue();

                if (daysOffSet.contains(dow)) continue;

                LocalDateTime startLdt = LocalDateTime.of(candidateDate, start);
                LocalDateTime endLdt = LocalDateTime.of(candidateDate, end);

                ZonedDateTime startZdt = startLdt.atZone(zone);
                ZonedDateTime endZdt = endLdt.atZone(zone);

                if (!endZdt.isAfter(startZdt)) {
                    endZdt = endZdt.plusDays(1);
                }

                if (endZdt.toInstant().toEpochMilli() > now.toInstant().toEpochMilli()) {
                    targetStartZdt = startZdt;
                    targetEndZdt = endZdt;
                    break;
                }
            }

            if (targetStartZdt == null) {
                Log.w(TAG, "No upcoming shift found (checked 14 days).");
                return;
            }

            long inReminderAt = targetStartZdt.toInstant().toEpochMilli() - THIRTY_MIN_MS;
            long outReminderAt = targetEndZdt.toInstant().toEpochMilli() + THIRTY_MIN_MS;

            long nowMs = System.currentTimeMillis();
            if (inReminderAt > nowMs) {
                scheduleAlarm(context, employeeId, "REMINDER_CLOCK_IN", inReminderAt,
                        "Clock In Reminder", "Your shift starts in 30 minutes. Please clock in.");
                Log.i(TAG, "Scheduled clock-in reminder at " + inReminderAt);
            } else {
                Log.i(TAG, "Skipping clock-in reminder (time passed): " + inReminderAt);
            }

            if (outReminderAt > nowMs) {
                scheduleAlarm(context, employeeId, "REMINDER_CLOCK_OUT", outReminderAt,
                        "Clock Out Reminder", "Your shift ended 30 minutes ago. Please clock out if you haven't.");
                Log.i(TAG, "Scheduled clock-out reminder at " + outReminderAt);
            } else {
                Log.i(TAG, "Skipping clock-out reminder (time passed): " + outReminderAt);
            }

            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putLong(KEY_IN_TS, inReminderAt);
            editor.putLong(KEY_OUT_TS, outReminderAt);
            editor.putString(KEY_EMP, employeeId);
            editor.apply();

        } catch (Exception ex) {
            Log.e(TAG, "Error scheduling reminders: " + ex.getMessage(), ex);
        }
    }

    public static void cancelExistingReminders(Context context, String employeeId) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            PendingIntent piIn = buildPendingIntent(context, employeeId, "REMINDER_CLOCK_IN");
            PendingIntent piOut = buildPendingIntent(context, employeeId, "REMINDER_CLOCK_OUT");
            if (am != null) {
                am.cancel(piIn);
                am.cancel(piOut);
            }

            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().remove(KEY_IN_TS).remove(KEY_OUT_TS).remove(KEY_EMP).apply();
            Log.i(TAG, "Cancelled existing reminders for " + employeeId);
        } catch (Exception e) {
            Log.e(TAG, "Error cancelling reminders: " + e.getMessage(), e);
        }
    }

    public static void rescheduleFromPrefs(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long inTs = prefs.getLong(KEY_IN_TS, -1L);
            long outTs = prefs.getLong(KEY_OUT_TS, -1L);
            String emp = prefs.getString(KEY_EMP, null);

            long now = System.currentTimeMillis();
            if (emp == null) {
                Log.i(TAG, "No persisted reminders to reschedule.");
                return;
            }

            if (inTs > now) {
                scheduleAlarm(context, emp, "REMINDER_CLOCK_IN", inTs,
                        "Clock In Reminder", "Your shift starts in 30 minutes. Please clock in.");
                Log.i(TAG, "Rescheduled clock-in reminder: " + inTs);
            }
            if (outTs > now) {
                scheduleAlarm(context, emp, "REMINDER_CLOCK_OUT", outTs,
                        "Clock Out Reminder", "Your shift ended 30 minutes ago. Please clock out if you haven't.");
                Log.i(TAG, "Rescheduled clock-out reminder: " + outTs);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error rescheduling from prefs: " + e.getMessage(), e);
        }
    }

    private static PendingIntent buildPendingIntent(Context ctx, String emp, String action) {
        Intent intent = new Intent(ctx, NotificationReceiver.class);
        intent.setAction(action);
        intent.putExtra("employeeId", emp);
        int flags = PendingIntent.FLAG_NO_CREATE;
        flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, (emp + ":" + action).hashCode(), intent, flags);
    }

    @SuppressLint("ScheduleExactAlarm")
    private static void scheduleAlarm(Context ctx, String emp, String action, long whenMillis, String title, String message) {
        try {
            Intent intent = new Intent(ctx, NotificationReceiver.class);
            intent.setAction(action);
            intent.putExtra("title", title);
            intent.putExtra("message", message);
            intent.putExtra("employeeId", emp);

            int requestCode = (emp + ":" + action).hashCode();
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, intent, flags);

            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                Log.w(TAG, "AlarmManager is null; cannot schedule alarm.");
                return;
            }
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi);
        } catch (Exception e) {
            Log.e(TAG, "scheduleAlarm failed: " + e.getMessage(), e);
        }
    }

    @Nullable
    private static LocalTime[] parseScheduleToTimes(String schedule) {
        if (schedule == null) return null;
        schedule = schedule.trim();

        Pattern p1 = Pattern.compile("(\\d{1,2}:\\d{2})\\s*[-–—to]+\\s*(\\d{1,2}:\\d{2})", Pattern.CASE_INSENSITIVE);
        Matcher m1 = p1.matcher(schedule);
        if (m1.find()) {
            try {
                LocalTime t1 = parseLocalTime(m1.group(1));
                LocalTime t2 = parseLocalTime(m1.group(2));
                if (t1 != null && t2 != null) return new LocalTime[]{t1, t2};
            } catch (Exception ignored) {}
        }

        Pattern p2 = Pattern.compile("(\\d{1,2}(?::\\d{2})?\\s*(?:AM|PM|am|pm)?)\\s*[-–—to]+\\s*(\\d{1,2}(?::\\d{2})?\\s*(?:AM|PM|am|pm)?)");
        Matcher m2 = p2.matcher(schedule);
        if (m2.find()) {
            try {
                LocalTime t1 = parseLocalTime(m2.group(1));
                LocalTime t2 = parseLocalTime(m2.group(2));
                if (t1 != null && t2 != null) return new LocalTime[]{t1, t2};
            } catch (Exception ignored) {}
        }

        Pattern p3 = Pattern.compile("(\\d{1,2}:\\d{2}).*(\\d{1,2}:\\d{2})");
        Matcher m3 = p3.matcher(schedule);
        if (m3.find()) {
            try {
                LocalTime t1 = parseLocalTime(m3.group(1));
                LocalTime t2 = parseLocalTime(m3.group(2));
                if (t1 != null && t2 != null) return new LocalTime[]{t1, t2};
            } catch (Exception ignored) {}
        }

        return null;
    }

    @Nullable
    private static LocalTime parseLocalTime(String token) {
        if (token == null) return null;
        token = token.trim();
        try {

            if (token.matches("\\d{1,2}:\\d{2}")) {
                String[] parts = token.split(":");
                int h = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]);
                if (h >= 0 && h <= 23 && m >= 0 && m <= 59) return LocalTime.of(h, m);
            }

            Pattern p = Pattern.compile("(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM|am|pm)");
            Matcher mm = p.matcher(token);
            if (mm.find()) {
                int h = Integer.parseInt(Objects.requireNonNull(mm.group(1)));
                int m = 0;
                if (mm.group(2) != null) m = Integer.parseInt(Objects.requireNonNull(mm.group(2)));
                String ap = Objects.requireNonNull(mm.group(3)).toLowerCase(Locale.ROOT);
                if (ap.equals("pm") && h < 12) h += 12;
                if (ap.equals("am") && h == 12) h = 0;
                return LocalTime.of(h, m);
            }
        } catch (Exception e) {
            Log.w(TAG, "parseLocalTime failed for '" + token + "': " + e.getMessage());
        }
        return null;
    }

    private static Set<Integer> parseDaysOff(@Nullable String daysOff) {
        Set<Integer> out = new HashSet<>();
        if (daysOff == null) return out;
        String[] tokens = daysOff.split("[,;|]");
        for (String t : tokens) {
            t = t.trim();
            if (t.isEmpty()) continue;

            try {
                int v = Integer.parseInt(t);
                if (v >= 1 && v <= 7) {
                    out.add(v);
                    continue;
                }
            } catch (Exception ignored) {}
            String lower = t.toLowerCase(Locale.ROOT);
            if (lower.startsWith("mon")) out.add(1);
            else if (lower.startsWith("tue")) out.add(2);
            else if (lower.startsWith("wed")) out.add(3);
            else if (lower.startsWith("thu")) out.add(4);
            else if (lower.startsWith("fri")) out.add(5);
            else if (lower.startsWith("sat")) out.add(6);
            else if (lower.startsWith("sun")) out.add(7);
        }
        return out;
    }
}
