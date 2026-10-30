package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.model.InvoiceDetails;

import java.math.BigDecimal;
import java.util.List;

/**
 * Page object for the details of one invoice ({@code /account/invoices/{id}}), opened with the
 * "Details" link of the invoice list.
 *
 * <p>The general, billing address and payment data are shown in read-only inputs, so they are read
 * from the {@code value} property. The ordered products are lines of a table without
 * {@code data-test} hooks; a line is found by the product name.
 */
public class InvoiceDetailsPage extends BasePage {

  private static final By INVOICE_NUMBER = By.cssSelector("[data-test='invoice-number']");
  private static final By INVOICE_DATE = By.cssSelector("[data-test='invoice-date']");
  private static final By TOTAL = By.cssSelector("[data-test='total']");
  private static final By STREET = By.cssSelector("[data-test='street']");
  private static final By POSTAL_CODE = By.cssSelector("[data-test='postal_code']");
  private static final By CITY = By.cssSelector("[data-test='city']");
  private static final By STATE = By.cssSelector("[data-test='state']");
  private static final By COUNTRY = By.cssSelector("[data-test='country']");
  private static final By PAYMENT_METHOD = By.cssSelector("[data-test='payment-method']");

  /**
   * Cells of the "Product" column, one per product line.
   */
  private static final By PRODUCT_NAMES = By.xpath("//table//tbody/tr/td[2]");

  /**
   * Table line of a product. The name cell ends with a non-breaking space, which
   * {@code normalize-space()} does not remove, so it is replaced with a plain space first.
   */
  private static final String ROW_BY_PRODUCT =
      "//table//tbody/tr[td[2][normalize-space(translate(., ' ', ' '))='%s']]";

  private static By quantityCell(String productName) {
    return By.xpath(String.format(ROW_BY_PRODUCT, productName) + "/td[1]");
  }

  private static By unitPriceCell(String productName) {
    return By.xpath(String.format(ROW_BY_PRODUCT, productName) + "/td[3]");
  }

  private static By productTotalCell(String productName) {
    return By.xpath(String.format(ROW_BY_PRODUCT, productName) + "/td[4]");
  }

  /**
   * Waits until the page shows the expected invoice, which confirms that the right invoice is open
   * and its data has been loaded.
   *
   * @param expectedInvoiceNumber invoice number expected in the "Invoice Number" field
   */
  public InvoiceDetailsPage(String expectedInvoiceNumber) {
    wait.until(ExpectedConditions.attributeToBe(INVOICE_NUMBER, "value", expectedInvoiceNumber));
  }

  /**
   * Reads everything the page shows about the invoice, to compare it with the expected invoice in
   * one assertion.
   *
   * @return general data, billing address, payment method and all product lines
   */
  @Step("Read the invoice details")
  public InvoiceDetails getDetails() {
    List<InvoiceDetails.Line> lines = getProductNames().stream()
        .map(name -> new InvoiceDetails.Line(
            name, getQuantity(name), getProductPrice(name), getProductTotal(name)))
        .toList();
    return new InvoiceDetails(
        getNumber(), getInvoiceDate(), getTotal(), getStreet(), getPostalCode(), getCity(),
        getState(), getCountry(), getPaymentMethod(), lines);
  }

  /**
   * Reads the invoice number.
   *
   * @return invoice number, e.g. {@code INV-2026000358}
   */
  @Step("Read the invoice number")
  public String getNumber() {
    return readValue(INVOICE_NUMBER);
  }

  /**
   * Reads the invoice date.
   *
   * @return date and time as shown, e.g. {@code 2026-10-25 11:55:24}
   */
  @Step("Read the invoice date")
  public String getInvoiceDate() {
    return readValue(INVOICE_DATE);
  }

  /**
   * Reads the total of the invoice. The page shows it as {@code $ 70.75}, with a space after the
   * currency sign.
   *
   * @return total without the currency sign
   */
  @Step("Read the invoice total")
  public BigDecimal getTotal() {
    return new BigDecimal(readValue(TOTAL).replace("$", "").trim());
  }

  /**
   * Reads the billing street.
   *
   * @return street, e.g. {@code Studzienna}
   */
  @Step("Read the billing street")
  public String getStreet() {
    return readValue(STREET);
  }

  /**
   * Reads the billing postal code.
   *
   * @return postal code, e.g. {@code 54-610}
   */
  @Step("Read the billing postal code")
  public String getPostalCode() {
    return readValue(POSTAL_CODE);
  }

  /**
   * Reads the billing city.
   *
   * @return city, e.g. {@code Mokrzyska}
   */
  @Step("Read the billing city")
  public String getCity() {
    return readValue(CITY);
  }

  /**
   * Reads the billing state.
   *
   * @return state, e.g. {@code lubuskie}
   */
  @Step("Read the billing state")
  public String getState() {
    return readValue(STATE);
  }

  /**
   * Reads the billing country.
   *
   * @return country code, e.g. {@code PL}
   */
  @Step("Read the billing country")
  public String getCountry() {
    return readValue(COUNTRY);
  }

  /**
   * Reads the payment method.
   *
   * @return payment method as shown, e.g. {@code Cash on Delivery}
   */
  @Step("Read the payment method")
  public String getPaymentMethod() {
    return readValue(PAYMENT_METHOD);
  }

  /**
   * Reads the names of all products of the invoice, one per line of the products table.
   *
   * @return product names, in the order of the table
   */
  @Step("Read the product names of the invoice")
  public List<String> getProductNames() {
    return wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(PRODUCT_NAMES))
        .stream()
        .map(cell -> cell.getText().replace(' ', ' ').trim())
        .toList();
  }

  /**
   * Reads the quantity of a product line.
   *
   * @param productName name of the product, as shown in the table
   * @return ordered quantity
   */
  @Step("Read the quantity of '{productName}'")
  public int getQuantity(String productName) {
    return Integer.parseInt(
        wait.until(ExpectedConditions.visibilityOfElementLocated(quantityCell(productName)))
            .getText().trim());
  }

  /**
   * Reads the unit price of a product line.
   *
   * @param productName name of the product, as shown in the table
   * @return unit price without the currency sign
   */
  @Step("Read the unit price of '{productName}'")
  public BigDecimal getProductPrice(String productName) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(unitPriceCell(productName)))
            .getText().replace("$", "").trim());
  }

  /**
   * Reads the total of a product line (unit price times quantity).
   *
   * @param productName name of the product, as shown in the table
   * @return line total without the currency sign
   */
  @Step("Read the total of '{productName}'")
  public BigDecimal getProductTotal(String productName) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(productTotalCell(productName)))
            .getText().replace("$", "").trim());
  }

  /**
   * Reads the text of a read-only input, waiting until it is visible. {@code getText()} is empty
   * for an input, so the {@code value} property is read.
   */
  private String readValue(By locator) {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(locator))
        .getAttribute("value");
  }
}
