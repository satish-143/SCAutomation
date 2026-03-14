package com.servicecloud.tests.MerchantCompilanceOperations;

import com.servicecloud.framework.annotations.DbData;
import com.servicecloud.framework.data.DB_QUERIES;
import com.servicecloud.framework.data.SQLiteManager;
import com.servicecloud.framework.data.TestData;
import com.servicecloud.framework.data.TestDataFactory;
import com.servicecloud.framework.pages.SalesforceLoginPage;
import com.servicecloud.tests.BaseTest;
import org.testng.annotations.Test;

public class CreateNewCaseTest extends BaseTest {

    @DbData(table = "newcasedetails", where = "caseType='merchant_compilance_operations'")
    @Test(dataProvider = "dbReader", dataProviderClass = TestDataFactory.class, description = "Test to create a new case in Merchant Compliance Operations with various statuses.")
    public void CaseCreation(TestData caseData)
    {
       TestData credentials  = SQLiteManager.getData(DB_QUERIES.LOGIN_CREDENTIALS.withParams("uat"));

        SalesforceLoginPage loginPage = new SalesforceLoginPage();
        loginPage.loginToSalesforce(credentials.get("username"), credentials.get("password") )
                .NavigateToUseCaseDashboard()
                .SelectMerchantComplaintOperationsOption()
                .SelectStatusOption(caseData.get("status"));

    }
}
