package com.servicecloud.framework.core;

import com.servicecloud.framework.driver.DriverFactory;
import com.servicecloud.framework.reporting.Log;
import com.servicecloud.framework.utils.WaitUtils;
import org.openqa.selenium.*;

import java.util.function.BooleanSupplier;

public class SmartElement {

    private final By locator;
    private final By shadowLocator;

    public SmartElement(By locator) {
        this.locator = locator;
        this.shadowLocator = null;
    }

    public SmartElement(By hostLocator, By shadowLocator) {
        this.locator = hostLocator;
        this.shadowLocator = shadowLocator;
    }

    private WebElement getElement() {
        if (shadowLocator != null) {
            return WaitUtils.waitUntilShadowElementVisible(locator, shadowLocator);
        } else {
            return WaitUtils.waitUntilVisible(locator);
        }
    }

    public void click() {
        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                WebElement element = (shadowLocator == null)
                        ? WaitUtils.waitUntilClickable(locator)
                        : WaitUtils.waitUntilClickable(getElement());
                element.click();
                Log.info("Clicked on element: " + locator);
                return;

            } catch (StaleElementReferenceException e) {
                if (attempt == maxAttempts) {
                    Log.error("Stale element completely failed: " + locator, e);
                    throw e;
                }
                Log.warn("Stale DOM. Retrying click... Attempt: " + attempt + " for " + locator);

            } catch (ElementClickInterceptedException e) {
                Log.warn("Click intercepted. Using JS Fallback for: " + locator);
                WebElement element = getElement();
                ((JavascriptExecutor) DriverFactory.getDriver()).executeScript("arguments[0].click();", element);
                Log.info("Clicked on element (via JS): " + locator);
                return;
            }
        }
    }

    public void type(String text) {
        clearAndType(text);
    }

    public SmartElement clearAndType(String text) {
        WebElement element = getElement();
        element.clear();
        element.sendKeys(text);
        String logText = locator.toString().toLowerCase().contains("password") ? "********" : text;
        Log.info("Typed '" + logText + "' into element: " + locator); // ⬅️ UNIFIED LOGGING
        return this;
    }

    public SmartElement append(String text) {
        WebElement element = getElement();
        element.sendKeys(text);
        String logText = locator.toString().toLowerCase().contains("password") ? "********" : text;
        Log.info("Appended '" + logText + "' into element: " + locator);
        return this;
    }

    public String getText() {
        String text = getElement().getText().trim();
        Log.info("Extracted text: '" + text + "' from element: " + locator);
        return text;
    }

    public SmartElement check() {
        return setChecked(true);
    }

    public SmartElement uncheck() {
        return setChecked(false);
    }

    public SmartElement setChecked(boolean shouldBeChecked) {
        WebElement element = getElement();
        boolean current = element.isSelected();
        if (current != shouldBeChecked) {
            click();
            Log.info("Updated selection state to " + shouldBeChecked + " for: " + locator);
        }
        return this;
    }

    public boolean isVisible() {
        return safeBoolean(() -> getElement().isDisplayed());
    }

    public boolean isEnabled() {
        return safeBoolean(() -> getElement().isEnabled());
    }

    public boolean isSelected() {
        return safeBoolean(() -> getElement().isSelected());
    }

    public boolean isPresent() {
        return safeBoolean(() -> {
            if (shadowLocator == null) {
                return !DriverFactory.getDriver().findElements(locator).isEmpty();
            }

            WebDriver driver = DriverFactory.getDriver();
            WebElement host = driver.findElement(locator);
            return !host.getShadowRoot().findElements(shadowLocator).isEmpty();
        });
    }

    private boolean safeBoolean(BooleanSupplier action) {
        try {
            return action.getAsBoolean();
        } catch (Exception e) {
            return false;
        }
    }
}