package com.servicecloud.tests;

import com.servicecloud.framework.annotations.DbData;
import com.servicecloud.framework.data.TestData;
import com.servicecloud.framework.data.TestDataFactory;
import com.servicecloud.framework.pages.MerchantCompilanceOperations.NewUseCase;
import com.servicecloud.framework.pages.SalesforceLoginPage;
import com.servicecloud.framework.reporting.Log;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SalesforceLoginTest extends BaseTest {
    @DbData(table = "users", columns = {"username", "password"}, where = "environment='${env}'")
    @Test(dataProvider = "dbReader", dataProviderClass = TestDataFactory.class)
    public void verifySalesforceLogin(TestData loginData) {


        SalesforceLoginPage loginPage = new SalesforceLoginPage();
        NewUseCase mco = loginPage.loginToSalesforce(loginData.get("username"), loginData.get("password"))
                .NavigateToUseCaseDashboard()
                .SelectMerchantComplaintOperationsOption();


        String actualTitle = loginPage.getPageTitle();
        Log.info("Post-login Page Title: " + actualTitle);

        Assert.assertTrue(actualTitle.contains("Home"), "Login failed for valid user!");
    }
}