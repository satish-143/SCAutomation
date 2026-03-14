package com.servicecloud.framework.utils;

import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.driver.DriverFactory;
import com.servicecloud.framework.reporting.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

public final class WaitUtils {

    private static final String SALESFORCE_WAIT_ENABLED_KEY = "wait.salesforce.enabled";
    private static final String EVENTUAL_WAIT_TIMEOUT_SECONDS_KEY = "eventual.wait.timeout.seconds";
    private static final String EVENTUAL_WAIT_POLL_SECONDS_KEY = "eventual.wait.poll.seconds";

    private WaitUtils() {}

    private static WebDriverWait getWait() {
        int timeout = ConfigReader.getInt("timeout.seconds");
        return new WebDriverWait(DriverFactory.getDriver(), Duration.ofSeconds(timeout));
    }

    public static void navigateAndWait(String url) {
        Log.info("Navigating to URL: " + url);
        DriverFactory.getDriver().get(url);
        waitForSalesforceLightning();
    }

    /**
     * Waits for the Document Object Model (DOM) to be fully loaded.
     */
    public static void waitForPageLoad() {
        try {
            Function<WebDriver, Boolean> pageLoadCondition = driver ->
                    String.valueOf(((JavascriptExecutor) driver).executeScript("return document.readyState"))
                            .equals("complete");

            getWait().until(pageLoadCondition);
        } catch (TimeoutException e) {
            Log.error("Page Load Timeout: Document ReadyState did not complete in time.", e);
            throw e;
        }
    }

    public static void waitForSalesforceLightning() {
        waitForPageLoad();

        if (!ConfigReader.getBoolean(SALESFORCE_WAIT_ENABLED_KEY)) {
            Log.info("Skipping Salesforce Aura wait because '" + SALESFORCE_WAIT_ENABLED_KEY + "' is false.");
            return;
        }

        try {
            Function<WebDriver, Boolean> auraReadyCondition = driver -> {
                try {
                    return (Boolean) ((JavascriptExecutor) driver)
                            .executeScript("return (window.$A === undefined || window.$A.clientService.inFlightXHRs() === 0);");
                } catch (Exception e) {
                    return true;
                }
            };
            getWait().until(auraReadyCondition);
        } catch (TimeoutException e) {
            Log.warn("Salesforce Aura framework wait timed out. Continuing anyway...");
        }
    }

    /**
     * Waits for an element to be visible and clickable.
     */
    public static WebElement waitUntilClickable(WebElement element) {
        try {
            return getWait().until(ExpectedConditions.elementToBeClickable(element));
        } catch (TimeoutException e) {
            Log.error("Timeout waiting for element to be clickable.", e);
            throw e;
        }
    }

    public static WebElement waitUntilVisible(By locator) {
        try {
            return getWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
        } catch (TimeoutException e) {
            Log.error("Timeout waiting for element visibility: " + locator, e);
            throw e;
        }
    }

    public static WebElement waitUntilClickable(By locator) {
        try {
            return getWait().until(ExpectedConditions.elementToBeClickable(locator));
        } catch (TimeoutException e) {
            Log.error("Timeout waiting for element to be clickable: " + locator, e);
            throw e;
        }
    }

    public static WebElement waitUntilShadowElementVisible(By hostLocator, By shadowLocator) {
        try {
            return getWait().until(driver -> {
                try {
                    WebElement element = driver.findElement(hostLocator).getShadowRoot().findElement(shadowLocator);
                    return element.isDisplayed() ? element : null;
                } catch (NoSuchElementException | org.openqa.selenium.StaleElementReferenceException e) {
                    return null;
                }
            });
        } catch (TimeoutException e) {
            Log.error("Timeout waiting for shadow element visibility: " + hostLocator + " -> " + shadowLocator, e);
            throw e;
        }
    }

    public static WebElement waitUntilVisibleWithRefresh(By targetLocator, By refreshButtonLocator) {
        return waitUntilVisibleWithRefresh(
                targetLocator,
                refreshButtonLocator,
                ConfigReader.getIntOrDefault(EVENTUAL_WAIT_TIMEOUT_SECONDS_KEY, 120),
                ConfigReader.getIntOrDefault(EVENTUAL_WAIT_POLL_SECONDS_KEY, 5)
        );
    }

    public static WebElement waitUntilVisibleWithRefresh(By targetLocator,
                                                         By refreshButtonLocator,
                                                         int timeoutSeconds,
                                                         int pollSeconds) {
        WebDriver driver = DriverFactory.getDriver();

        try {
            return new FluentWait<>(driver)
                    .withTimeout(Duration.ofSeconds(timeoutSeconds))
                    .pollingEvery(Duration.ofSeconds(pollSeconds))
                    .ignoring(NoSuchElementException.class)
                    .ignoring(StaleElementReferenceException.class)
                    .until(currentDriver -> {
                        List<WebElement> matches = currentDriver.findElements(targetLocator);
                        if (!matches.isEmpty() && matches.get(0).isDisplayed()) {
                            return matches.get(0);
                        }

                        clickRefreshIfAvailable(currentDriver, refreshButtonLocator);
                        return null;
                    });
        } catch (TimeoutException e) {
            Log.error("Timed out waiting for target element after refresh polling: " + targetLocator, e);
            throw e;
        }
    }

    private static void clickRefreshIfAvailable(WebDriver driver, By refreshButtonLocator) {
        try {
            List<WebElement> refreshButtons = driver.findElements(refreshButtonLocator);
            if (!refreshButtons.isEmpty()) {
                WebElement refreshButton = refreshButtons.get(0);
                if (refreshButton.isDisplayed() && refreshButton.isEnabled()) {
                    refreshButton.click();
                }
            }
        } catch (Exception e) {
            Log.warn("Refresh action failed while polling; retrying until timeout. Locator: " + refreshButtonLocator);
        }
    }

}