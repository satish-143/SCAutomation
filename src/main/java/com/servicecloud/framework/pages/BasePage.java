package com.servicecloud.framework.pages;

import com.servicecloud.framework.core.SmartElement;
import com.servicecloud.framework.driver.DriverFactory;
import com.servicecloud.framework.reporting.Log;
import com.servicecloud.framework.utils.WaitUtils;
import org.openqa.selenium.By;

public abstract class BasePage {

    protected SmartElement $(By locator) {
        return new SmartElement(locator);
    }

    protected SmartElement $(By hostLocator, By shadowLocator) {
        return new SmartElement(hostLocator, shadowLocator);
    }

    /**
     * Common Navigation Method
     */
    public void navigateTo(String url) {
        WaitUtils.navigateAndWait(url);
    }

    public String getPageTitle() {
        String title = DriverFactory.getDriver().getTitle();
        Log.info("Current Page Title is: '" + title + "'");
        return title;
    }
}