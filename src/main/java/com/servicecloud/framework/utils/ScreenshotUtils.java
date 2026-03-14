package com.servicecloud.framework.utils;

import com.servicecloud.framework.driver.DriverFactory;
import com.servicecloud.framework.reporting.Log;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

public final class ScreenshotUtils {

    private ScreenshotUtils() {}

    /**
     * Captures a screenshot as a Base64 string to embed directly into the HTML report.
     */
    public static String getBase64Screenshot() {
        WebDriver driver = DriverFactory.getDriver();
        if (driver != null) {
            try {
                return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
            } catch (Exception e) {
                Log.error("Failed to capture screenshot", e);
            }
        }
        return "";
    }
}