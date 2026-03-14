package com.servicecloud.framework.reporting;

import com.aventstack.extentreports.ExtentTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.function.Consumer;

public final class Log {
    // SLF4J Logger
    private static final Logger logger = LoggerFactory.getLogger(Log.class);
    private static final ThreadLocal<Boolean> stepsEnabled = ThreadLocal.withInitial(() -> true);

    private Log() {}

    public static void info(String message) {
        logger.info(message); // Console/File only (technical logs)
    }

    public static void warn(String message) {
        logger.warn(message);
    }

    public static void error(String message) {
        logger.error(message);
    }

    public static void error(String message, Throwable t) {
        logger.error(message, t);
    }

    /** Human-readable step for Extent report; does not log to console/file. */
    public static void step(String message) {
        withExtentTest(test -> test.info(message));
    }

    /** Human-readable failed step for Extent report; does not log to console/file. */
    public static void stepFail(String message) {
        withExtentTest(test -> test.fail(message));
    }

    /** Human-readable failed step with throwable for Extent report; no console/file log. */
    public static void stepFail(String message, Throwable t) {
        withExtentTest(test -> test.fail(message).fail(t));
    }

    /** Enable or disable step logging to Extent for the current thread. */
    public static void enableSteps(boolean enable) {
        stepsEnabled.set(enable);
    }

    private static void withExtentTest(Consumer<ExtentTest> action) {
        if (Boolean.TRUE.equals(stepsEnabled.get())) {
            Optional.ofNullable(ExtentManager.getTest()).ifPresent(action);
        }
    }
}