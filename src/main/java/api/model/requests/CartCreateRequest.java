package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Request body of {@code POST /carts}. Both fields are optional: only the fields that are not
 * {@code null} are sent. A cart created with coordinates gives location discounts to the items
 * added to it.
 *
 * @param lat latitude of the customer
 * @param lng longitude of the customer
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CartCreateRequest(
    Double lat,
    Double lng) {
}
