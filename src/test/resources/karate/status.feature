@smoke
Feature: GET /status
  Scenario: the API identifies itself as Toolshop
    Given url apiUrl
    And path 'status'
    When method get
    Then status 200
    And match response contains read('classpath:karate/schemas/status.json')
    And match response.app_name == 'Toolshop'