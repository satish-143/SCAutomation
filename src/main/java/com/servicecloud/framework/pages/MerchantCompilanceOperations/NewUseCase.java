package com.servicecloud.framework.pages.MerchantCompilanceOperations;

import com.servicecloud.framework.pages.BasePage;
import org.openqa.selenium.By;

public class NewUseCase extends BasePage {

	private final By CaseStatusOption = By.xpath("//div/span/*[text()='Status']/parent::span/following-sibling::div[@class='slds-form-element__control']");

	public NewUseCase SelectStatusOption(String status) {
		$(CaseStatusOption).click();
		return this;
	}
}
