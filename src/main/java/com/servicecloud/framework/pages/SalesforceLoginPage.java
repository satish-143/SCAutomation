package com.servicecloud.framework.pages;

import com.servicecloud.framework.reporting.Report;
import com.servicecloud.framework.utils.WaitUtils;
import org.openqa.selenium.By;

public class SalesforceLoginPage extends BasePage {

    private final By usernameInput = By.id("username");
    private final By passwordInput = By.id("password");
    private final By loginButton = By.id("Login");
    private final By errorMessage = By.id("error");

    public UseCaseDashboard loginToSalesforce(String username, String password) {
        Report.step("Login: enter username");
        $(usernameInput).type(username);
        Report.step("Login: enter password");
        $(passwordInput).type(password);
        Report.step("Login: click Login");
        $(loginButton).click();
        return new UseCaseDashboard();
    }

    public String getErrorMessage() {
        return $(errorMessage).getText();
    }

    public String waitForErrorMessageWithRefresh(By refreshButton) {
        return WaitUtils.waitUntilVisibleWithRefresh(errorMessage, refreshButton).getText().trim();
    }
}