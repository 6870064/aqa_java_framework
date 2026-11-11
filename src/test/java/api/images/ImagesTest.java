package api.images;

import api.base.BaseApiTest;
import api.client.ImagesClient;
import api.client.ProductsClient;
import api.model.responses.ProductImage;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of {@code GET /images}, the public list of the product pictures. The endpoint is
 * read-only, so the tests only read the seeded data.
 */
public class ImagesTest extends BaseApiTest {

  private final ImagesClient images = new ImagesClient(SPEC);

  /**
   * The list holds every picture with the data needed to show and credit it.
   */
  @Test
  @DisplayName("GET /images returns 200 and all product images")
  @Description("""
      1. Request GET /images.
      2. Verify the response status is 200 and the list is not empty.
      3. Verify every image has an id, a file name, a title and the author and source data.
      4. Verify the image ids are unique.
      """)
  void getImagesReturnsAllImagesTest() {
    Response response = images.getImages();

    assertThat(response.statusCode()).as("get all images").isEqualTo(200);
    List<ProductImage> all = List.of(response.as(ProductImage[].class));
    assertAll(
        () -> assertThat(all).as("all images").isNotEmpty().allSatisfy(image -> {
          assertThat(image.id()).as("image id").isNotBlank();
          assertThat(image.fileName()).as("image file name").isNotBlank();
          assertThat(image.title()).as("image title").isNotBlank();
          assertThat(image.byName()).as("image author name").isNotBlank();
          assertThat(image.byUrl()).as("image author url").isNotBlank();
          assertThat(image.sourceName()).as("image source name").isNotBlank();
          assertThat(image.sourceUrl()).as("image source url").isNotBlank();
        }),
        () -> assertThat(all)
            .as("image ids")
            .extracting(ProductImage::id)
            .doesNotHaveDuplicates());
  }

  /**
   * The picture of every product on the catalogue page is in the image list.
   */
  @Test
  @DisplayName("GET /images contains the pictures of the catalogue products")
  @Description("""
      1. Request the first catalogue page: GET /products?page=1.
      2. Request GET /images and verify the response status is 200.
      3. Verify the image of every product of the page is in the list of images.
      """)
  void getImagesContainsCatalogueImagesTest() {
    List<ProductResponse> catalogue =
        new ProductsClient(SPEC).getProducts(1).as(ProductPage.class).data();

    Response response = images.getImages();

    assertThat(response.statusCode()).as("get all images").isEqualTo(200);
    assertThat(List.of(response.as(ProductImage[].class))).as("ids of all images")
        .extracting(ProductImage::id)
        .containsAll(catalogue.stream().map(product -> product.productImage().id()).toList());
  }
}
