package com.servicecloud.framework.reporting;

/**
 * Thin alias for human-readable Extent steps. Use this from pages/tests
 * instead of Log to avoid exposing technical logging or retry toggles.
 */
public final class Report {

    private Report() {}

    /** Logs a human-readable INFO step to the Extent report. */
    public static void step(String message) {
        Log.step(message);
    }

    /** Logs a human-readable FAIL step to the Extent report. */
    public static void stepFail(String message) {
        Log.stepFail(message);
    }

    /** Logs a FAIL step with throwable to the Extent report. */
    public static void stepFail(String message, Throwable t) {
        Log.stepFail(message, t);
    }
}

