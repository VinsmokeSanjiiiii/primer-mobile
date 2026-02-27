package com.example.primer3.utils;

import com.example.primer3.models.CoverageItem;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CoverageUtils {
    public static void sortCoverageByDateDesc(List<CoverageItem> items) {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy", Locale.US);
        Collections.sort(items, (o1, o2) -> {
            Date d1 = parseSafeDate(o1.getCoverageDate(), sdf);
            Date d2 = parseSafeDate(o2.getCoverageDate(), sdf);
            // Descending order (d2 compared to d1)
            return d2.compareTo(d1);
        });
    }

    private static Date parseSafeDate(String dateStr, SimpleDateFormat sdf) {
        try {
            if (dateStr == null) return new Date(0); // Epoch fallback
            return sdf.parse(dateStr);
        } catch (ParseException e) {
            // Try fallback format if necessary or return old date
            return new Date(0);
        }
    }

    public static String formatDuration(String hoursStr) {
        if (hoursStr == null || hoursStr.isEmpty()) return "0 Hrs";
        try {
            double hours = Double.parseDouble(hoursStr);
            if (hours == (long) hours) {
                return String.format(Locale.US, "%d Hrs", (long) hours);
            } else {
                return String.format(Locale.US, "%.1f Hrs", hours);
            }
        } catch (NumberFormatException e) {
            return hoursStr + " Hrs"; // Fallback to raw string
        }
    }
}