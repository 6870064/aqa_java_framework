package api;

import api.client.ProductsClient;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * API test for the public product catalogue.
 */
public class ProductsApiTest extends BaseApiTest {

  @Test
  @DisplayName("GET /products returns the first page with 9 products")
  void firstPageIsReturned() {
    Response response = new ProductsClient(SPEC).getProducts(1);

    assertThat(response.statusCode()).isEqualTo(200);

    assertThat(response.jsonPath().getInt("current_page")).isEqualTo(1);
    assertThat(response.jsonPath().getInt("per_page")).isEqualTo(9);
    assertThat(response.jsonPath().getList("data.name",
        String.class))
        .hasSize(9)
        .doesNotContainNull();
  }
}
