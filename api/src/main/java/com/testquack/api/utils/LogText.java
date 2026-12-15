package com.testquack.api.utils;

/** Client-supplied values in log lines. */
public final class LogText {

    private LogText() {
    }

    /** No control characters (so no forged log lines) and at most 64 characters. Null becomes "". */
    public static String safe(String value) {
        if (value == null) {
            return "";
        }
        String flat = value.replaceAll("\\p{Cntrl}", "?");
        return flat.length() > 64 ? flat.substring(0, 64) + "..." : flat;
    }
}
