Feature: /categories read endpoints

  Background:
    * url apiUrl
    * def categorySchema = read('classpath:karate/schemas/category.json')

  Scenario: GET /categories is a flat list matching the schema
    Given path 'categories'
    When method get
    Then status 200
    And match each response contains categorySchema
    And match each response contains { sub_categories: '##null' }
    * def roots = karate.filter(response, function(c){ return c.parent_id == null })
    And match roots[*].name contains ['Hand Tools', 'Power Tools', 'Other']
    * def ids = get response[*].id
    * def children = karate.filter(response, function(c){ return c.parent_id != null })
    * def parentIds = karate.distinct(karate.map(children, function(c){ return c.parent_id }))
    And match ids contains parentIds

  Scenario Outline: GET /categories/tree/{id} returns 404 for an unknown id '<id>'
    Given path 'categories', 'tree', '<id>'
    When method get
    Then status 404
    And match response.message == 'Requested item not found'

    Examples:
      | id               |
      | no-such-category |
      | 0                |
