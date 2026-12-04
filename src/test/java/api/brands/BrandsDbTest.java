package api.brands;

import api.model.requests.BrandRequest;
import api.model.responses.Brand;
import db.dao.BrandRow;
import db.dao.BrandsDao;
import helpers.BrandRequestFactory;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tags.Db;

import static org.assertj.core.api.Assertions.assertThat;

@Db
public class BrandsDbTest extends BaseBrandsTest {

  private final BrandsDao brandsDao = new BrandsDao();

  @Test
  @DisplayName("POST /brands stores the brand in the database")
  @Description("""
      1. Create a brand with POST /brands as the admin.
      2. Read the row from the 'brands' table by the returned id.
      3. Verify the row exists and its name and slug equal the request.
      """)
  void createdBrandIsStoredInDbTest() {
    BrandRequest request = BrandRequestFactory.valid();

    Brand created = createBrand(request);

    assertThat(brandsDao.findById(created.id()))
        .as("row of the created brand in the DB")
        .contains(new BrandRow(created.id(), request.name(), request.slug()));
  }

  @Test
  @DisplayName("DELETE /brands/{id} removes the brand from the database")
  @Description("""
      1. Create a brand with POST /brands as the admin.
      2. Delete it with DELETE /brands/{id} as the admin.
      3. Verify the response status is 204.
      4. Verify the 'brands' table has no row with this id.
      """)
  void deletedBrandIsRemovedFromDbTest() {
    Brand created = createBrand(BrandRequestFactory.valid());

    int status = brands.delete(created.id(), adminToken()).statusCode();

    assertThat(status).as("delete the brand").isEqualTo(204);
    assertThat(brandsDao.findById(created.id()))
        .as("row of the deleted brand in the DB")
        .isEmpty();
  }
}