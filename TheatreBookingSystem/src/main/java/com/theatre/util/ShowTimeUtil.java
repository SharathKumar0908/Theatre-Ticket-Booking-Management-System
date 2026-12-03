package com.theatre.util;

import java.time.LocalTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper for the "show time format check": times are accepted as hh:mm AM/PM
 * (e.g. "6:30 pm", "06:30 PM") and always stored in the normalised form "06:30 PM".
 */
public final class ShowTimeUtil {

    /** Bean Validation regex (must be a compile-time constant for annotations). */
    public static final String PATTERN = "(?i)^(0?[1-9]|1[0-2]):[0-5][0-9]\\s?(AM|PM)$";

    private static final Pattern TIME =
            Pattern.compile("^(0?[1-9]|1[0-2]):([0-5][0-9])\\s?(AM|PM)$", Pattern.CASE_INSENSITIVE);

    private ShowTimeUtil() {
    }

    public static boolean isValid(String value) {
        return value != null && TIME.matcher(value.trim()).matches();
    }

    /** "6:30 pm" -> "06:30 PM". Throws IllegalArgumentException for a bad format. */
    public static String normalize(String value) {
        Matcher m = match(value);
        return String.format(Locale.ROOT, "%02d:%s %s",
                Integer.parseInt(m.group(1)), m.group(2), m.group(3).toUpperCase(Locale.ROOT));
    }

    public static LocalTime toLocalTime(String value) {
        Matcher m = match(value);
        int hour = Integer.parseInt(m.group(1)) % 12;
        if ("PM".equalsIgnoreCase(m.group(3))) {
            hour += 12;
        }
        return LocalTime.of(hour, Integer.parseInt(m.group(2)));
    }

    private static Matcher match(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Show time is required");
        }
        Matcher m = TIME.matcher(value.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Show time must be in hh:mm AM/PM format, e.g. 06:30 PM");
        }
        return m;
    }
}
