package com.servicecloud.framework.listeners;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.reporting.ExtentManager;
import com.servicecloud.framework.reporting.Log;
import com.servicecloud.framework.utils.ScreenshotUtils;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class TestListener implements ITestListener {

    private static final ExtentReports extent = ExtentManager.getReporter();
    private static final Map<String, Integer> ATTEMPT_COUNTER = new ConcurrentHashMap<>();
    private static final Map<String, ExtentTest> LATEST_TEST_BY_KEY = new ConcurrentHashMap<>();
    private static final ThreadLocal<Integer> CURRENT_ATTEMPT = new ThreadLocal<>();
    private static final ThreadLocal<Integer> MAX_ATTEMPTS = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> LOG_THIS_ATTEMPT = ThreadLocal.withInitial(() -> true);

    @Override
    public void onStart(ITestContext context) {
        Log.info("Starting Test Suite execution: " + context.getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        String key = buildInvocationKey(result);
        String displayName = buildDisplayName(result);
        int attempt = recordAttempt(key);
        int maxAttempts = resolveMaxAttempts();
        String attemptLabel = formatAttemptLabel(attempt, maxAttempts);

        LOG_THIS_ATTEMPT.set(true);
        Log.enableSteps(true);

        Log.info("========== STARTING TEST: " + result.getMethod().getMethodName() + attemptLabel + " ==========");

        if (attempt > 1) {
            discardPreviousExtentTest(key);
        }
        ExtentTest test = extent.createTest(displayName + attemptLabel);
        LATEST_TEST_BY_KEY.put(key, test);
        ExtentManager.setTest(test);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        Log.info("========== TEST PASSED: " + result.getMethod().getMethodName() + formatAttemptLabel() + " ==========");
        if (LOG_THIS_ATTEMPT.get()) {
            withExtentTest(test -> test.pass("Test Passed Successfully"));
            ExtentManager.unload();
        }
        Log.enableSteps(true);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        Log.error("========== TEST FAILED: " + result.getMethod().getMethodName() + formatAttemptLabel() + " ==========" , result.getThrowable());
        if (LOG_THIS_ATTEMPT.get()) {
            withExtentTest(test -> attachScreenshotAndThrowable(test, result, Status.FAIL));
            ExtentManager.unload();
        }
        Log.enableSteps(true);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        Log.warn("========== TEST SKIPPED: " + result.getMethod().getMethodName() + formatAttemptLabel() + " ==========");
        if (LOG_THIS_ATTEMPT.get()) {
            withExtentTest(test -> attachScreenshotAndThrowable(test, result, Status.SKIP));
            ExtentManager.unload();
        }
        Log.enableSteps(true);
    }

    @Override
    public void onFinish(ITestContext context) {
        extent.flush(); // Generates the final HTML report
        ExtentManager.applyPostFlushBranding();
        Log.info("Finished Test Suite execution. Report generated.");
    }

    private void withExtentTest(Consumer<ExtentTest> action) {
        Optional.ofNullable(ExtentManager.getTest()).ifPresent(action);
    }

    private String buildParamLabel(Object[] parameters) {
        if (parameters == null || parameters.length == 0) {
            return "no-data";
        }

        return Arrays.stream(parameters)
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }

    /** Prefer @Test description; fall back to method name + params. */
    private String buildDisplayName(ITestResult result) {
        String description = Optional.ofNullable(result.getMethod().getDescription())
                .map(String::trim)
                .filter(desc -> !desc.isEmpty())
                .orElse(null);

        if (description != null) {
            return description;
        }

        String paramLabel = buildParamLabel(result.getParameters());
        return result.getMethod().getMethodName() + " [" + paramLabel + "]";
    }

    private void attachScreenshotAndThrowable(ExtentTest test, ITestResult result, Status status) {
        String statusText = status == Status.FAIL ? "Test Failed" : "Test Skipped";
        Throwable throwable = result.getThrowable();

        String base64Screenshot = ScreenshotUtils.getBase64Screenshot();
        try {
            if (base64Screenshot != null && !base64Screenshot.isBlank()) {
                attachClickableThumbnail(test, base64Screenshot, status);
            }
        } catch (Exception e) {
            Log.error("Failed to attach base64 screenshot to Extent report", e);
        }

        if (status == Status.FAIL) {
            test.fail(throwable != null ? throwable : new RuntimeException(statusText));
        } else {
            test.skip(throwable != null ? throwable : new RuntimeException(statusText));
        }
    }

    private void attachClickableThumbnail(ExtentTest test, String base64Screenshot, Status status) {
        String dataUri = "data:image/png;base64," + base64Screenshot;

        String html = "<div style='margin-top:6px;'>"
                + "<a class='sc-zoom' href='" + dataUri + "'>Screenshot (click to zoom)</a><br/>"
                + "<img class='sc-thumb' src='" + dataUri + "' alt='Screenshot'/>"
                + "</div>";

        test.log(status, html);
    }

    private void setStepLoggingForAttempt(ITestResult result) {
        // Deprecated in favor of decideLoggingForAttempt
    }

    private String buildInvocationKey(ITestResult result) {
        String methodId = result.getMethod().getQualifiedName();
        String params = buildParamLabel(result.getParameters());
        return methodId + "|" + params;
    }

    private int recordAttempt(String key) {
        int attempt = ATTEMPT_COUNTER.merge(key, 1, Integer::sum);
        CURRENT_ATTEMPT.set(attempt);
        return attempt;
    }

    private int resolveMaxAttempts() {
        int retryLimit = ConfigReader.getInt("retry.count");
        int maxAttempts = retryLimit + 1;
        MAX_ATTEMPTS.set(maxAttempts);
        return maxAttempts;
    }

    private String formatAttemptLabel(int attempt, int maxAttempts) {
        if (maxAttempts <= 1) {
            return "";
        }
        return " (attempt " + attempt + " of " + maxAttempts + ")";
    }

    private String formatAttemptLabel() {
        Integer attempt = CURRENT_ATTEMPT.get();
        Integer max = MAX_ATTEMPTS.get();
        if (attempt == null || max == null || max <= 1) {
            return "";
        }
        return " (attempt " + attempt + " of " + max + ")";
    }

    private void discardPreviousExtentTest(String key) {
        ExtentTest previous = LATEST_TEST_BY_KEY.remove(key);
        if (previous == null) {
            return;
        }

        try {
            Method removeMethod = ExtentReports.class.getMethod("removeTest", ExtentTest.class);
            removeMethod.invoke(extent, previous);
            return;
        } catch (Exception ignored) {
            // removeTest not available; fall back to model cleanup
        }

        try {
            Object model = previous.getModel();
            clearCollection(model, "getLogs");
            clearCollection(model, "getMedia");
            clearCollection(model, "getNodes");
        } catch (Exception e) {
            Log.warn("Could not discard previous attempt for test key: " + key);
        }
    }

    private void clearCollection(Object target, String methodName) {
        try {
            Method m = target.getClass().getMethod(methodName);
            Object value = m.invoke(target);
            if (value instanceof Collection<?>) {
                ((Collection<?>) value).clear();
            }
        } catch (Exception ignored) {
            // Best-effort cleanup; ignore if method is missing or inaccessible
        }
    }

}