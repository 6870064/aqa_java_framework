package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.math.BigDecimal;

public class CartPage extends BasePage {


  private static final String ROW_BY_TITLE =
      "//tr[.//span[@data-test='product-title' "
          + "and normalize-space(translate(., '\u00A0', ' '))='%s']]";

  private static By PROCEED_TO_SIGN_IN = By.cssSelector("[data-test='proceed-1']");

  private static By PROCEED_TO_BILLING_ADDRESS = By.cssSelector("[data-test='proceed-2']");

  private static By PROCEED_TO_PAYMENT = By.cssSelector("[data-test='proceed-3']");

  private static By CHECK_PAYMENT = By.cssSelector("[data-test='finish']");

  private static By quantityInput(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//input[@data-test='product-quantity']");
  }

  private static By unitPrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='product-price']");
  }

  private static By linePrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='line-price']");
  }

  private static final By LOGGED_IN_GREETING = By.xpath("//app-login//p[contains(normalize-space()," +
      "'you are already logged in')]");

  private static final By COUNTRY = By.cssSelector("[data-test='country']");

  private static final By POSTAL_CODE = By.cssSelector("[data-test='postal_code']");

  private static final By HOUSE_NUMBER = By.cssSelector("[data-test='house_number']");

  private static final By STREET = By.cssSelector("[data-test='street']");

  private static final By CITY = By.cssSelector("[data-test='city']");

  private static final By STATE = By.cssSelector("[data-test='state']");

  private static final By PAYMENT_METHOD = By.cssSelector("[data-test='payment-method']");

  private static final By PAYMENT_SUCCESS = By.cssSelector("[data-test='payment-success-message']");

  private static final By CONFIRM = By.cssSelector("[data-test='finish']");

  private static final By ORDER_CONFIRMATION = By.id("order-confirmation");



  @Step("Read the quantity of '{title}' in the cart")
  public int getQuantity(String title) {
    return Integer.parseInt(
        wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput(title)))
            .getAttribute("value"));
 }

  @Step("Read the unit price of '{title}' in the cart")
  public BigDecimal getUnitPrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(unitPrice(title)))
            .getText().replace("$", "").trim());
  }

  @Step("Read the line price of '{title}' in the cart")
  public BigDecimal getLinePrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(linePrice(title)))
            .getText().replace("$", "").trim());
  }

  @Step("Proceed from the cart to sign-in")
  public void proceedToSignIn() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_SIGN_IN)).click();
  wait.until(ExpectedConditions.visibilityOfElementLocated(LOGGED_IN_GREETING)).getText();
  }

  @Step("Proceed from sign-in to the billing address")
  public void proceedToBillingAddress() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_BILLING_ADDRESS)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(COUNTRY)).getText();
  }

  @Step("Select the country '{code}'")
  public void selectCountry(String code) {
    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(COUNTRY))).selectByValue(code);
  }

  @Step("Fill in the postal code '{postalCode}'")
  public void fillPostalCode(String postalCode) {
    fill(POSTAL_CODE, postalCode);
  }

  @Step("Fill in the house number '{houseNumber}'")
  public void fillHouseNumber(String houseNumber) {
    fill(HOUSE_NUMBER, houseNumber);
  }

  @Step("Fill in the street '{street}'")
  public void fillStreet(String street) {
    fill(STREET, street);
  }

  @Step("Fill in the city '{city}'")
  public void fillCity(String city) {
    fill(CITY, city);
  }

  @Step("Fill in the state '{state}'")
  public void fillState(String state) {
    fill(STATE, state);
  }

  @Step("Proceed from the billing address to payment")
  public void proceedToPayment() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_PAYMENT)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_METHOD)).getText();
  }

  @Step("Fill in the billing address")
  public void fillBillingAddress(
      String countryCode,
      String postalCode,
      String houseNumber,
      String street,
      String city,
      String state) {

    selectCountry(countryCode);
    fillPostalCode(postalCode);
    fillHouseNumber(houseNumber);
    fillStreet(street);
    fillCity(city);
    fillState(state);
  }

  @Step("Select the payment method '{paymentMethod}'")
  public void selectPaymentMethod(String paymentMethod) {
    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_METHOD))).selectByValue(paymentMethod);
    wait.until(ExpectedConditions.elementToBeClickable(CHECK_PAYMENT));
  }

  @Step("Check the payment")
  public void checkPayment(){
    wait.until(ExpectedConditions.elementToBeClickable(CHECK_PAYMENT)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(PAYMENT_SUCCESS)).getText();
  }

  @Step("Confirm the order")
  public void confirm() {
    wait.until(ExpectedConditions.elementToBeClickable(CONFIRM)).click();
  }

  @Step("Read the order confirmation")
  public String getOrderConfirmation() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(ORDER_CONFIRMATION)).getText();
  }

}
