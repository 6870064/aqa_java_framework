@ignore
Feature: delete a brand, used for clean-up
  Call with { id: '...', auth: { Authorization: 'Bearer ...' } }; any status is accepted.

  Scenario: DELETE /brands/{id}
    Given url apiUrl
    And path 'brands', id
    And headers auth
    When method delete
