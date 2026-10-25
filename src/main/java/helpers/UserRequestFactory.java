package helpers;

import api.model.requests.Address;
import api.model.requests.UserRequest;
import io.qameta.allure.Step;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Creates valid {@link UserRequest}s for {@code POST /users/register}.
 *
 * <p>Every call returns a new user with a random name, date of birth, unique email and freshly
 * generated password, so each test owns its data and tests can run in parallel. The email is
 * unique because the API rejects a duplicate with 409. Negative tests build their invalid request
 * from {@link #valid()} and replace the one field under test.
 */
public final class UserRequestFactory {

  private static final List<String> FIRST_NAMES =
      List.of("John", "Anna", "Michael", "Olga", "David", "Maria", "Peter", "Elena");
  private static final List<String> LAST_NAMES =
      List.of("Smith", "Ivanov", "Miller", "Petrova", "Brown", "Novak", "Wagner", "Kowalski");
  private static final String EMAIL_DOMAIN = "@example.com";

  /** Customer age range accepted by the API is 18..75 (exclusive); stay well inside it. */
  private static final int MIN_AGE_YEARS = 20;
  private static final int MAX_AGE_YEARS = 70;

  private UserRequestFactory() {
  }

  /**
   * A valid customer with every field filled, including the optional ones.
   *
   * @return a new request, never {@code null}
   */
  @Step("Build a valid user request")
  public static UserRequest valid() {
    return new UserRequest(
        randomFirstName(),
        randomLastName(),
        new Address("Main street", "12", "Vienna", "Vienna", "AT", "1010"),
        "0987654321",
        randomDob(),
        randomPassword(),
        randomEmail());
  }


  @Step("Build an invalid user request")
  public static UserRequest invalid() {
    return new UserRequest(
        randomFirstName(),
        "",
        new Address("Main street", "12", "Vienna", "Vienna", "AT", "1010"),
        "0987654321",
        randomDob(),
        randomPassword(),
        randomEmail());
  }

  /**
   * A valid customer without the optional fields ({@code phone}, {@code houseNumber},
   * {@code state}); they are not sent at all.
   *
   * @return a new request, never {@code null}
   */
  @Step("Build a valid user request without optional fields")
  public static UserRequest validWithoutOptionalFields() {
    return new UserRequest(
        randomFirstName(),
        randomLastName(),
        new Address("Main street", null, "Vienna", null, "AT", "1010"),
        null,
        randomDob(),
        randomPassword(),
        randomEmail());
  }

  /**
   * @return a random first name
   */
  @Step("Generate a random first name")
  public static String randomFirstName() {
    return pick(FIRST_NAMES);
  }

  /**
   * @return a random last name
   */
  @Step("Generate a random last name")
  public static String randomLastName() {
    return pick(LAST_NAMES);
  }

  /**
   * @return a random date of birth as {@code yyyy-MM-dd}, making the customer 20 to 70 years old
   */
  @Step("Generate a random date of birth")
  public static String randomDob() {
    ThreadLocalRandom random = ThreadLocalRandom.current();
    LocalDate dob = LocalDate.now()
        .minusYears(random.nextInt(MIN_AGE_YEARS, MAX_AGE_YEARS + 1))
        .minusDays(random.nextInt(365));
    return dob.toString();
  }

  /**
   * @return an email that no other call returns
   */
  @Step("Generate a random email")
  public static String randomEmail() {
    return "user-" + UUID.randomUUID() + EMAIL_DOMAIN;
  }

  /**
   * Generates a password that satisfies the API rules: at least 8 characters, upper and lower
   * case, a digit and a symbol. The random part makes it different on every call.
   *
   * @return a new valid password
   */
  @Step("Generate a random password")
  public static String randomPassword() {
    return "Aa1!" + UUID.randomUUID();
  }

  private static String pick(List<String> values) {
    return values.get(ThreadLocalRandom.current().nextInt(values.size()));
  }
}
