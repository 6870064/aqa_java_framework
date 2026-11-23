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

public class AllureResponseTxtFilter implements Filter {

  private static final List<String> TEXT_TYPES = List.of("json", "text", "xml", "html");
  // the login response carries a token: never put it into the report
  private static final Pattern TOKEN =
      Pattern.compile("(\"access_token\"\\s*:\\s*\")[^\"]+(\")");

  @Override
  public Response filter(FilterableRequestSpecification request,
                         FilterableResponseSpecification responseSpec, FilterContext ctx) {
    Response response = ctx.next(request, responseSpec);
    String title = request.getMethod() + " " + request.getURI();
    Allure.addAttachment("Response " + title + " -> " + response.getStatusCode(),
        "text/plain", toText(title, response), ".txt");
    return response;
  }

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

  // images and PDFs (ImagesTest, invoice PDF) are not dumped as text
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