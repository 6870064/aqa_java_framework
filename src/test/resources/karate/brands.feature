Feature: /brands read endpoints

  Background:
    * url apiUrl
    * def brandSchema = read('classpath:karate/schemas/brand.json')

  Scenario: GET /brands returns all brands matching the schema
    Given path 'brands'
    When method get
    Then status 200
    And match response == '#[_ > 0]'
    And match each response contains brandSchema
    And match response[*].name contains ['ForgeFlex Tools', 'MightyCraft Hardware']

  Scenario: GET /brands/{id} returns 404 for an unknown id
    Given path 'brands', 'no-such-brand'
    When method get
    Then status 404
    And match response.message == 'Requested item not found'

  Scenario: GET /brands/search matches a short query as part of the name
    Given path 'brands', 'search'
    And param q = 'ool'
    When method get
    Then status 200
    And match each response contains brandSchema
    And match each response[*].name == '#regex (?i).*ool.*'
    And match response[*].name contains 'ForgeFlex Tools'
