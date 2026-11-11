package perf;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.UncheckedIOException;

/**
 * Turns the DTO records of {@code api.model} into JSON request bodies for Gatling.
 *
 * <p>Gatling takes a request body as a string ({@code StringBody}), it does not serialize objects
 * itself the way RestAssured does. Building the body from the same records as the API tests keeps
 * one source of truth for the field names and the {@code @JsonProperty} / {@code @JsonInclude}
 * rules of the contract.
 */
public class PerfJson {

  /**
   * One mapper for the whole run: creating an {@link ObjectMapper} is expensive, and once
   * configured it is thread-safe, so all virtual users share it.
   */
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Utility class: only static methods, no instances. */
  private PerfJson() {
  }

  /**
   * Serializes a request body to JSON, the same way RestAssured would send it.
   *
   * <p>Gatling calls the body lambda ({@code session -> ...}) for every request, and that lambda
   * may not throw checked exceptions, so the {@link JsonProcessingException} of Jackson is
   * rethrown unchecked.
   *
   * @param body DTO to send, for example a {@code LoginRequest}
   * @return the JSON of the body
   * @throws UncheckedIOException if Jackson cannot serialize the body
   */
  public static String toJson(Object body) {
    try {
      return MAPPER.writeValueAsString(body);
    } catch (JsonProcessingException e) {
      throw new UncheckedIOException(e);
    }
  }
}
