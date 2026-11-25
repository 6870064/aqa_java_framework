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

  Scenario: GET /categories/tree returns the roots with their children nested
    Given path 'categories', 'tree'
    When method get
    Then status 200
    And match each response contains { parent_id: '#null', sub_categories: '#array' }
    And match response[*].name contains ['Hand Tools', 'Power Tools', 'Other']
    * def handTools = karate.filter(response, function(c){ return c.name == 'Hand Tools' })[0]
    * def pliers = karate.filter(handTools.sub_categories, function(c){ return c.name == 'Pliers' })
    And match pliers == '#[1]'
    And match pliers[0] contains { parent_id: '#(handTools.id)', sub_categories: [] }

  Scenario: GET /categories/tree?by_category_slug=hand-tools returns only that root
    Given path 'categories', 'tree'
    And param by_category_slug = 'hand-tools'
    When method get
    Then status 200
    And match response == '#[1]'
    And match response[0].name == 'Hand Tools'
    And match response[0].sub_categories == '#[_ > 0]'

  Scenario Outline: GET /categories/tree?by_category_slug=<slug> is empty for a slug without a root
    Given path 'categories', 'tree'
    And param by_category_slug = '<slug>'
    When method get
    Then status 200
    And match response == []

    Examples:
      | slug         |
      | pliers       |
      | no-such-slug |
