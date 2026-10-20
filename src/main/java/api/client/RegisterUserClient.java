package api.client;

import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public class RegisterUserClient {

  private final RequestSpecification spec;

  public RegisterUserClient(RequestSpecification spec) {
    this.spec = spec;
  }

  public Response register(UserRequest userRequest) {
    return given()
        .spec(spec)
        .body(userRequest)
        .when()
        .post("/users/register");
  }
}
