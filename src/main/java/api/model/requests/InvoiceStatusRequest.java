package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PUT /invoices/{id}/status}.
 *
 * <p>{@code status} is sent even when {@code null}, so negative tests can use it; the optional
 * {@code statusMessage} is left out when {@code null}.
 *
 * @param status        {@code AWAITING_FULFILLMENT}, {@code ON_HOLD}, {@code AWAITING_SHIPMENT},
 *                      {@code SHIPPED} or {@code COMPLETED}, upper case
 * @param statusMessage note for the customer, 5 to 50 characters, optional
 */
public record InvoiceStatusRequest(
    String status,
    @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("status_message")
    String statusMessage) {

  /**
   * @param status the new status
   * @return a request that sets only the status
   */
  public static InvoiceStatusRequest of(String status) {
    return new InvoiceStatusRequest(status, null);
  }
}
