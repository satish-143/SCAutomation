package com.servicecloud.framework.pages;

import com.servicecloud.framework.pages.MerchantCompilanceOperations.NewUseCase;
import org.openqa.selenium.By;

public class UseCaseDashboard extends  SalesforceLoginPage{
    private final By appLauncherButton = By.xpath("//div[contains(@class,'appLauncher')]");
    private final By customerCareOption = By.xpath("//one-app-launcher-menu-item[contains(@class, 'slds-dropdown__item')]/a[./div[normalize-space(.)='Customer Care']]");
    private final By CasesOnMenuOption = By.xpath("//a[contains(@class, 'menuItem') and contains(., 'Cases')]");
    private final By newCaseButton = By.cssSelector("div[title='New']");
    private final By merchantComplaintOperationsOption = By.xpath("//span[text()='Merchant Complaint Operations']");
    private final By F1ComplaintOperationsOption = By.xpath("//span[text()='FI Complaint Operations']");
    private final By merchantLegalDealSupport = By.xpath("//span[text()='Merchant Legal Deal Support']");
    private final By merchantOperations = By.xpath("//span[text()='Merchant Operations']");
    private final By partnerMerchantOperations = By.xpath("//span[text()='Partner Merchant Operations']");
    private final By quarantinedCase = By.xpath("//span[text()='Quarantined Case']");
    private final By UKComplaintOperations = By.xpath("//span[text()='UK Complaint Operations']");

    public UseCaseDashboard NavigateToUseCaseDashboard() {
        $(appLauncherButton).click();
        $(customerCareOption).click();
        $(CasesOnMenuOption).click();
        return this;
    }


    public NewUseCase SelectMerchantComplaintOperationsOption() {
        $(newCaseButton).click();
        $(merchantComplaintOperationsOption).click();
        return new NewUseCase();
    }

}
