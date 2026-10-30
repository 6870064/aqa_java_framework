package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.checkout.CartPage;

import java.util.List;

public class ProductPage extends BasePage {

  private static final By PRODUCT_NAME = By.cssSelector("h1[data-test='product-name']");
  private static final By ADD_TO_CART = By.cssSelector("[data-test='add-to-cart']");
  private static final By INCREASE_QUANTITY = By.cssSelector("[data-test='increase-quantity']");
  private static final By CART_QUANTITY = By.cssSelector("[data-test='cart-quantity']");
  private static final By TOAST_MESSAGE = By.cssSelector("#toast-container .toast-success .toast-message");
  private static final By CART = By.cssSelector("[data-test='nav-cart']");
  private static final By PRICE = By.cssSelector("[data-test='unit-price']");


  /**
   * Waits until the product page shows the expected product name, which confirms that the right
   * product is open and its data has been rendered.
   *
   * @param expectedTitle product name expected in the page heading
   */
  public ProductPage(String expectedTitle) {
    wait.until(ExpectedConditions.textToBe(PRODUCT_NAME, expectedTitle));
  }

  /**
   * Reads the number on the cart icon in the header. The icon is absent while the cart is empty,
   * so a missing badge counts as zero.
   *
   * @return number of items in the cart, {@code 0} if the badge is not shown
   */
  private int getCartCount() {
    List<WebElement> badge = driver.findElements(CART_QUANTITY);
    return badge.isEmpty() ? 0 :
        Integer.parseInt(badge.get(0).getText().trim());
  }

  /**
   * Adds the given number of units of this product to the cart and checks the result: the success
   * toast appears and disappears, and the cart counter grows by exactly {@code productAmount}.
   *
   * @param productAmount number of units to add, must be greater than zero
   * @throws IllegalArgumentException if {@code productAmount} is zero or negative
   */
  @Step("Add {productAmount} item(s) to the cart")
  public void addToCart(int productAmount) {
    if (productAmount <= 0) {
      throw new IllegalArgumentException("Amount of products should be more than 0");
    }

    int before = getCartCount();
    int expected = before + productAmount;

    for (int i = 0; i < productAmount - 1; i++) {
      wait.until(ExpectedConditions.elementToBeClickable(INCREASE_QUANTITY)).click();
    }
    wait.until(ExpectedConditions.elementToBeClickable(ADD_TO_CART)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(TOAST_MESSAGE));
    wait.until(ExpectedConditions.invisibilityOfElementLocated(TOAST_MESSAGE));
    wait.until(driver -> getCartCount() == expected);
  }

  @Step("Open cart")
  public CartPage openCart() {
    wait.until(ExpectedConditions.elementToBeClickable(CART)).click();
    return new CartPage();
  }

  @Step("Get product price")
  public double getProductPrice() {
    return Double.parseDouble(wait.until(ExpectedConditions.visibilityOfElementLocated(PRICE)).getText());
  }
  }