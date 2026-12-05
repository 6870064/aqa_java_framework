Feature: /products read endpoints
  Regression and contract checks next to ProductsReadTest. Public endpoints, seeded data is only read.

  Background:
    * url apiUrl
    * def productSchema = read('classpath:karate/schemas/product.json')
    * def pageSize = 9

  Scenario: GET /products returns the first page with paging metadata
    Given path 'products'
    And param page = 1
    When method get
    Then status 200
    And match response contains { current_page: 1, per_page: '#(pageSize)', from: 1, to: '#(pageSize)' }
    And match response.last_page == Math.ceil(response.total / pageSize)
    And match response.data == '#[pageSize]'
    And match each response.data contains productSchema

  Scenario: page 2 continues page 1 without repeating a product
    Given path 'products'
    And param page = 1
    When method get
    Then status 200
    * def firstIds = get response.data[*].id

    Given path 'products'
    And param page = 2
    When method get
    Then status 200
    And match response.current_page == 2
    * def secondIds = get response.data[*].id
    * def repeated = karate.filter(secondIds, function(id){ return firstIds.indexOf(id) >= 0 })
    And match repeated == []

  Scenario Outline: GET /products?<filter> returns only matching products
    Given path 'products'
    And param <filter> = true
    When method get
    Then status 200
    And match response.data == '#[_ > 0]'
    And match each response.data contains { <field>: true }

    Examples:
      | filter       | field           |
      | is_rental    | is_rental       |
      | eco_friendly | is_eco_friendly |

  Scenario: GET /products?between=price,10,20 keeps the bounds
    Given path 'products'
    And param between = 'price,10,20'
    When method get
    Then status 200
    And match response.data == '#[_ > 0]'
    And match each response.data contains { price: '#? _ >= 10 && _ <= 20' }

  Scenario Outline: GET /products?sort=price,<direction> orders the page by price
    Given path 'products'
    And param sort = 'price,<direction>'
    When method get
    Then status 200
    * def prices = get response.data[*].price
    * def sorted = karate.sort(prices, function(p){ return p })
    * if ('<direction>' == 'desc') sorted = sorted.reverse()
    And match prices == sorted

    Examples:
      | direction |
      | asc       |
      | desc      |

  Scenario Outline: GET /products/<path> returns 404 for an unknown id
    Given path 'products', '<path>'
    When method get
    Then status 404
    And match response.message == 'Requested item not found'

    Examples:
      | path            |
      | no-such-product |

    # BUG: /products/{unknown id}/related returns 500 instead of 404. Skipped by KarateApiTest
    # (tag @known-bug); run it with -DknownBugs=true to check whether it is fixed
    @known-bug
    Examples:
      | path                    |
      | no-such-product/related |
