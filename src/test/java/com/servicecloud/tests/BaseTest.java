package com.servicecloud.tests;

import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.driver.DriverFactory;
import com.servicecloud.framework.utils.WaitUtils;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.util.HashMap;
import java.util.Map;

public abstract class BaseTest {

    Map<String, String> scenarioData = new HashMap<>();
    @BeforeMethod(alwaysRun = true)
    public void setup() {
        // Fresh browser for every invocation (data row or retry)
        DriverFactory.initDriver();

        // Navigate to the environment URL (e.g., QA or UAT)
        String appUrl = ConfigReader.get("app.url");
        WaitUtils.navigateAndWait(appUrl);
    }

    @AfterMethod(alwaysRun = true)
    public void teardown() {
        // Close and clean thread-local driver after each invocation
        DriverFactory.quitDriver();
    }
}