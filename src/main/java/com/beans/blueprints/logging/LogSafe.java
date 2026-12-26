package com.beans.blueprints.logging;

/** Cleans user-supplied text before it is logged, so a username cannot forge extra log lines. */
public final class LogSafe {

    private LogSafe() {
    }

    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        String oneLine = value.replaceAll("\\p{Cntrl}", "_");
        return oneLine.length() > 64 ? oneLine.substring(0, 64) + "..." : oneLine;
    }
}
