package api.client;

import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /reports} endpoints. Returns raw responses; assertions
 * belong to the tests.
 *
 * <p>Every report is admin only and rate limited to 60 requests per minute per user. Every method
 * takes an access token; {@code null} sends the request without the {@code Authorization} header.
 */
public class ReportsClient {

  /** Path of {@code GET /reports/total-sales-per-country}. */
  public static final String TOTAL_SALES_PER_COUNTRY = "/reports/total-sales-per-country";
  /** Path of {@code GET /reports/top10-purchased-products}. */
  public static final String TOP10_PURCHASED_PRODUCTS = "/reports/top10-purchased-products";
  /** Path of {@code GET /reports/top10-best-selling-categories}. */
  public static final String TOP10_BEST_SELLING_CATEGORIES = "/reports/top10-best-selling-categories";
  /** Path of {@code GET /reports/total-sales-of-years}. */
  public static final String TOTAL_SALES_OF_YEARS = "/reports/total-sales-of-years";
  /** Path of {@code GET /reports/average-sales-per-month}. */
  public static final String AVERAGE_SALES_PER_MONTH = "/reports/average-sales-per-month";
  /** Path of {@code GET /reports/average-sales-per-week}. */
  public static final String AVERAGE_SALES_PER_WEEK = "/reports/average-sales-per-week";
  /** Path of {@code GET /reports/customers-by-country}. */
  public static final String CUSTOMERS_BY_COUNTRY = "/reports/customers-by-country";

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public ReportsClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Requests any report without parameters.
   *
   * @param path  one of the path constants of this class
   * @param token access token, or {@code null} to send no token
   * @return the raw response: 200 with a JSON array for an admin, 401 without a valid token, 403
   *         for a customer, 429 above the rate limit
   */
  @Step("Get the report '{path}'")
  public Response get(String path, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .when()
        .get(path);
  }

  /**
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/total-sales-per-country}
   */
  @Step("Get the total sales per country report")
  public Response totalSalesPerCountry(@Param(mode = Mode.MASKED) String token) {
    return get(TOTAL_SALES_PER_COUNTRY, token);
  }

  /**
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/top10-purchased-products}
   */
  @Step("Get the top 10 purchased products report")
  public Response top10PurchasedProducts(@Param(mode = Mode.MASKED) String token) {
    return get(TOP10_PURCHASED_PRODUCTS, token);
  }

  /**
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/top10-best-selling-categories}
   */
  @Step("Get the top 10 best selling categories report")
  public Response top10BestSellingCategories(@Param(mode = Mode.MASKED) String token) {
    return get(TOP10_BEST_SELLING_CATEGORIES, token);
  }

  /**
   * Total sales of the last year and the current one.
   *
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/total-sales-of-years}
   */
  @Step("Get the total sales of years report")
  public Response totalSalesOfYears(@Param(mode = Mode.MASKED) String token) {
    return get(TOTAL_SALES_OF_YEARS, token);
  }

  /**
   * Total sales per year for the current year and the given number of years before it.
   *
   * @param years number of years before the current one, sent as is (a test may pass text)
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/total-sales-of-years?years=...}: one row per
   *         year, ascending, years without sales with total 0
   */
  @Step("Get the total sales of years report for '{years}'")
  public Response totalSalesOfYears(Object years, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .queryParam("years", years)
        .when()
        .get(TOTAL_SALES_OF_YEARS);
  }

  /**
   * Average sales per month of the current year.
   *
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/average-sales-per-month}
   */
  @Step("Get the average sales per month report")
  public Response averageSalesPerMonth(@Param(mode = Mode.MASKED) String token) {
    return get(AVERAGE_SALES_PER_MONTH, token);
  }

  /**
   * Average sales per month of a year.
   *
   * @param year  calendar year, sent as is
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/average-sales-per-month?year=...}: always 12
   *         rows
   */
  @Step("Get the average sales per month report for '{year}'")
  public Response averageSalesPerMonth(Object year, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .queryParam("year", year)
        .when()
        .get(AVERAGE_SALES_PER_MONTH);
  }

  /**
   * Average sales per week of the current year.
   *
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/average-sales-per-week}
   */
  @Step("Get the average sales per week report")
  public Response averageSalesPerWeek(@Param(mode = Mode.MASKED) String token) {
    return get(AVERAGE_SALES_PER_WEEK, token);
  }

  /**
   * Average sales per week of a year.
   *
   * @param year  calendar year, sent as is
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/average-sales-per-week?year=...}: always 52
   *         rows
   */
  @Step("Get the average sales per week report for '{year}'")
  public Response averageSalesPerWeek(Object year, @Param(mode = Mode.MASKED) String token) {
    return authorized(token)
        .queryParam("year", year)
        .when()
        .get(AVERAGE_SALES_PER_WEEK);
  }

  /**
   * @param token access token, or {@code null} to send no token
   * @return the raw response of {@code GET /reports/customers-by-country}
   */
  @Step("Get the customers by country report")
  public Response customersByCountry(@Param(mode = Mode.MASKED) String token) {
    return get(CUSTOMERS_BY_COUNTRY, token);
  }

  private RequestSpecification authorized(String token) {
    RequestSpecification request = given().spec(spec);
    return token == null ? request : request.auth().oauth2(token);
  }
}
