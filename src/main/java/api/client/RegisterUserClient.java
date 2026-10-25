package api.client;

import api.model.requests.LoginRequest;
import api.model.requests.UserRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public class RegisterUserClient {

  private final RequestSpecification spec;

  public RegisterUserClient(RequestSpecification spec) {
    this.spec = spec;
  }

  @Step("Register a user")
  public Response register(@Param(mode = Mode.HIDDEN) UserRequest userRequest) {
    return given()
        .spec(spec)
        .body(userRequest)
        .when()
        .post("/users/register");
  }
}
