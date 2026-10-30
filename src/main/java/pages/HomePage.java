package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class HomePage extends BasePage {


  private static final By SEARCH_QUERY = By.cssSelector("[data-test='search-query']");

  private static final By SEARCH_SUBMIT = By.cssSelector("[data-test='search-submit']");

  /**
   * Searches the catalogue for a text and submits the search. The product list is replaced by the
   * result; wait for the product you expect when you open it.
   *
   * @param query search text, e.g. the unique name of a product
   * @return this page, to allow chaining
   */
  @Step("Search the catalogue for '{query}'")
  public HomePage search(String query) {
    fill(SEARCH_QUERY, query);
    wait.until(ExpectedConditions.elementToBeClickable(SEARCH_SUBMIT)).click();
    return this;
  }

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
