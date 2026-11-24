package api.base;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.http.Header;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.util.List;
import java.util.regex.Pattern;

/**
 * RestAssured filter that attaches every response to the Allure report as a plain-text
 * {@code .txt} file: request line, status line, response time, headers and the body.
 *
 * <p>The attachment lands in the current Allure step, i.e. inside the {@code @Step} of the API
 * client method that sent the request. JSON is pretty-printed; the value of
 * {@code access_token} is masked so tokens never get into the report; binary bodies (images,
 * PDF) are replaced by their size and content type.
 *
 * <p>Meant to be added to {@link BaseApiTest#SPEC} next to {@code AllureRestAssured}, which
 * attaches the same exchange as HTML. The filter has no state, so it is safe in parallel runs.
 */
public class AllureResponseTxtFilter implements Filter {

  /** Fragments of a content type whose body is printed as text. */
  private static final List<String> TEXT_TYPES = List.of("json", "text", "xml", "html");
  /** {@code "access_token": "..."} in a login response; the value is replaced by {@code ***}. */
  private static final Pattern TOKEN =
      Pattern.compile("(\"access_token\"\\s*:\\s*\")[^\"]+(\")");

  /**
   * Sends the request, then attaches the response as text.
   *
   * @param request      request about to be sent
   * @param responseSpec expected response specification
   * @param ctx          filter chain; {@code ctx.next(...)} sends the request
   * @return the response, unchanged
   */
  @Override
  public Response filter(FilterableRequestSpecification request,
                         FilterableResponseSpecification responseSpec, FilterContext ctx) {
    Response response = ctx.next(request, responseSpec);
    String title = request.getMethod() + " " + request.getURI();
    Allure.addAttachment("Response " + title + " -> " + response.getStatusCode(),
        "text/plain", toText(title, response), ".txt");
    return response;
  }

  /**
   * Builds the text of the attachment.
   *
   * @param title    HTTP method and full URI of the request
   * @param response received response
   * @return status line, time, headers and body, one header per line
   */
  private static String toText(String title, Response response) {
    StringBuilder text = new StringBuilder()
        .append(title).append('\n')
        .append(response.getStatusLine()).append('\n')
        .append("Time: ").append(response.getTime()).append(" ms\n\n");
    for (Header header : response.getHeaders().asList()) {
      text.append(header.getName()).append(": ").append(header.getValue()).append('\n');
    }
    text.append('\n').append(body(response));
    return text.toString();
  }

  /**
   * Returns the body as text: pretty-printed with the token masked, or a placeholder for a
   * binary body (images, invoice PDF).
   *
   * @param response received response
   * @return printable body
   */
  private static String body(Response response) {
    String contentType = response.getContentType();
    boolean isText = contentType == null || contentType.isBlank()
        || TEXT_TYPES.stream().anyMatch(contentType::contains);
    if (!isText) {
      return "<binary body, " + response.asByteArray().length + " bytes, " + contentType + ">";
    }
    return TOKEN.matcher(response.getBody().asPrettyString()).replaceAll("$1***$2");
  }
}
