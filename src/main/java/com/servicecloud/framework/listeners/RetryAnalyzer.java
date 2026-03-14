package com.servicecloud.framework.listeners;

import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.reporting.Log;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public class RetryAnalyzer implements IRetryAnalyzer {

    private int counter = 0;
    // Reads the max retry count from config.properties (e.g., retry.count=2)
    private static final int RETRY_LIMIT = ConfigReader.getInt("retry.count");

    /**
     * This method is called by TestNG automatically when a test fails.
     * @param result The result of the failed test.
     * @return true if the test should be retried, false otherwise.
     */
    @Override
    public boolean retry(ITestResult result) {
        if (counter < RETRY_LIMIT) {
            counter++;
            Log.warn("Test Failed: " + result.getName() + ". Retrying... Attempt #" + counter);
            return true; // TestNG will re-run the test
        }
        return false; // TestNG will mark the test as failed and stop retrying
    }
}