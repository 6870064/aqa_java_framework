package api.model.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsersPage(
   @JsonProperty("current_page") int currentPage,
   @JsonProperty("per_page") int perPage,
   @JsonProperty("last_page") int lastPage,
   int from,
   int to,
   int total,
   List<UserListItem> data) {}
