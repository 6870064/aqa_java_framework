package pages.components;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;
import pages.InvoicesPage;

public class Header extends BasePage {

  private static final By MENU = By.cssSelector("[data-test='nav-menu']");
  private static final By MY_INVOICES = By.cssSelector("[data-test='nav-my-invoices']");


  @Step("Open the invoices page from the user menu")
  public InvoicesPage openInvoices() {
    selectMenuItem(MY_INVOICES);
    wait.until(ExpectedConditions.urlContains("/account/invoices"));
    return new InvoicesPage();
  }

  private void selectMenuItem(By item) {
    WebElement menu = wait.until(ExpectedConditions.elementToBeClickable(MENU));
    if (!"true".equals(menu.getAttribute("aria-expanded"))) {
      menu.click();
    }
    wait.until(ExpectedConditions.elementToBeClickable(item)).click();
  }
}
