package com.scs.util;

/** CBSE-style 9-point grading from percentage. */
public final class GradeUtil {

    public static final double PASS_PERCENT = 33.0;

    private GradeUtil() { }

    public static String gradeFor(double percent) {
        if (percent >= 91) return "A1";
        if (percent >= 81) return "A2";
        if (percent >= 71) return "B1";
        if (percent >= 61) return "B2";
        if (percent >= 51) return "C1";
        if (percent >= 41) return "C2";
        if (percent >= PASS_PERCENT) return "D";
        return "E";
    }

    public static double percent(double marks, double max) {
        return max <= 0 ? 0 : Math.round(marks * 1000.0 / max) / 10.0;   // one decimal place
    }
}
