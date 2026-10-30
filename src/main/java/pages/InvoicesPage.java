package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import pages.model.InvoiceListRow;

import java.math.BigDecimal;

public class InvoicesPage extends BasePage {

  private static final By PAGE_TITLE = By.cssSelector("h1[data-test='page-title']");

  private static final String ROW_BY_NUMBER = "//tr[td[1][normalize-space()='%s']]";

  private static By billingAddress(String invoiceNumber) {
    return By.xpath(String.format(ROW_BY_NUMBER, invoiceNumber) + "/td[2]");
  }

  private static By invoiceDate(String invoiceNumber) {
    return By.xpath(String.format(ROW_BY_NUMBER, invoiceNumber) + "/td[3]");
  }

  private static By total(String invoiceNumber) {
    return By.xpath(String.format(ROW_BY_NUMBER, invoiceNumber) + "/td[4]");
  }

  private static By detailsLink(String invoiceNumber) {
    return By.xpath(String.format(ROW_BY_NUMBER, invoiceNumber)
        + "//a[normalize-space()='Details']");
  }

  public InvoicesPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(PAGE_TITLE));
  }

  /**
   * Reads the whole row of an invoice, to compare it with the expected row in one assertion.
   *
   * @param invoiceNumber number of the invoice, as shown in the first column
   * @return the number, the billing address (the street), the date and the total of the row
   */
  @Step("Read the row of the invoice '{invoiceNumber}'")
  public InvoiceListRow getRow(String invoiceNumber) {
    return new InvoiceListRow(
        invoiceNumber,
        getBillingAddress(invoiceNumber),
        getInvoiceDate(invoiceNumber),
        getTotal(invoiceNumber));
  }

  @Step("Read the billing address of the invoice '{invoiceNumber}'")
  public String getBillingAddress(String invoiceNumber) {
    return wait.until(
        ExpectedConditions.visibilityOfElementLocated(billingAddress(invoiceNumber))).getText();
  }

  @Step("Read the date of the invoice '{invoiceNumber}'")
  public String getInvoiceDate(String invoiceNumber) {
    return wait.until(
        ExpectedConditions.visibilityOfElementLocated(invoiceDate(invoiceNumber))).getText();
  }

  @Step("Read the total of the invoice '{invoiceNumber}'")
  public BigDecimal getTotal(String invoiceNumber) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(total(invoiceNumber)))
            .getText().replace("$", "").trim());
  }

  @Step("Open the details of the invoice '{invoiceNumber}'")
  public InvoiceDetailsPage openDetails(String invoiceNumber) {
    wait.until(ExpectedConditions.elementToBeClickable(detailsLink(invoiceNumber))).click();
    return new InvoiceDetailsPage(invoiceNumber);
  }
}
