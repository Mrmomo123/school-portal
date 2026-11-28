package com.scs.util;

import java.util.regex.Pattern;

/** Simple server-side input validation helpers. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\- ]{7,15}$");

    private Validator() { }

    public static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    public static boolean isEmail(String s) { return s != null && EMAIL.matcher(s.trim()).matches(); }

    public static boolean isPhoneOrEmpty(String s) { return isBlank(s) || PHONE.matcher(s.trim()).matches(); }

    /** At least 8 characters with at least one letter and one digit. */
    public static boolean isStrongPassword(String s) {
        return s != null && s.length() >= 8 && s.matches(".*[A-Za-z].*") && s.matches(".*\\d.*");
    }

    public static String trim(String s) { return s == null ? null : s.trim(); }

    public static Integer toInt(String s) {
        try { return isBlank(s) ? null : Integer.valueOf(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }
}
