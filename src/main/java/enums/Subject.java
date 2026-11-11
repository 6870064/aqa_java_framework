package enums;

/**
 * Subjects of the contact form.
 *
 * <p>The {@link #value()} is what the subject select uses; it does not depend on the language. The
 * {@link #displayName()} is the English text the UI shows.
 */
public enum Subject {
  CUSTOMER_SERVICE("customer-service", "Customer service"),
  WEBMASTER("webmaster", "Webmaster"),
  RETURN("return", "Return"),
  PAYMENTS("payments", "Payments"),
  WARRANTY("warranty", "Warranty"),
  STATUS_OF_ORDER("status-of-order", "Status of my order");

  private final String value;
  private final String displayName;

  Subject(String value, String displayName) {
    this.value = value;
    this.displayName = displayName;
  }

  /**
   * @return the value of the select option
   */
  public String value() {
    return value;
  }

  /**
   * @return the English text the UI shows for the subject
   */
  public String displayName() {
    return displayName;
  }

  @Override
  public String toString() {
    return displayName;
  }
}
