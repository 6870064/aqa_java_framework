package api.model.requests;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /users/register}.
 *
 * <p>A required field set to {@code null} is sent as {@code null}, so negative tests can use it.
 * The optional {@code phone} is left out of the JSON when {@code null}, because the API answers
 * 422 to an explicit {@code null} there.
 *
 * @param firstName first name
 * @param lastName  last name
 * @param address   postal address
 * @param phone     phone number, optional
 * @param dob       date of birth, {@code yyyy-MM-dd}, the customer must be 18 to 75 years old
 * @param password  at least 8 characters, upper and lower case, a digit and a symbol
 * @param email     unique account email
 */
public record UserRequest(
    @JsonProperty("first_name") String firstName,
    @JsonProperty("last_name") String lastName,
    Address address,
    @JsonInclude(JsonInclude.Include.NON_NULL) String phone,
    String dob,
    String password,
    String email) {

  /**
   * @param firstName new first name, may be {@code null}
   * @return a copy of this request with only the first name replaced
   */
  public UserRequest withFirstName(String firstName) {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }

  /**
   * @param lastName new last name, may be {@code null}
   * @return a copy of this request with only the last name replaced
   */
  public UserRequest withLastName(String lastName) {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }

  /**
   * @param dob new date of birth, may be {@code null}
   * @return a copy of this request with only the date of birth replaced
   */
  public UserRequest withDob(String dob) {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }

  /**
   * @param password new password, may be {@code null}
   * @return a copy of this request with only the password replaced
   */
  public UserRequest withPassword(String password) {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }

  /**
   * @param email new email, may be {@code null}
   * @return a copy of this request with only the email replaced
   */
  public UserRequest withEmail(String email) {
    return new UserRequest(firstName, lastName, address, phone, dob, password, email);
  }
}
