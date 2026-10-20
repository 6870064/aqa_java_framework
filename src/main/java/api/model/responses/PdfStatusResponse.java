package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Body of {@code GET /invoices/{invoice_number}/download-pdf-status}. Unknown fields are ignored.
 *
 * @param status {@code NOT_INITIATED} (no PDF is planned: answered with 400), {@code INITIATED},
 *               {@code IN_PROGRESS} or {@code COMPLETED}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PdfStatusResponse(
    String status) {
}
