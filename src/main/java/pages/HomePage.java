package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class HomePage extends BasePage {


  private static By productCard(String title) {
    return By.xpath("//a[contains(@class, 'card')][.//h5[@data-test='product-name' "
        + "and normalize-space()='" + title + "']]");
  }

  @Step("Open product '{productTitle}'")
  public ProductPage openProduct(String productTitle) {
    wait.until(ExpectedConditions.elementToBeClickable(productCard(productTitle))).click();
    wait.until(ExpectedConditions.urlContains("/product"));
    return new ProductPage(productTitle);
  }
}
