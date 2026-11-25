Feature: POST /users/login
  Regression and contract checks next to UserAuthApiTest. Credentials come from config.Config.

  Background:
    * url apiUrl
    * def Config = Java.type('config.Config')

  Scenario: a customer logs in and gets a bearer token
    Given path 'users', 'login'
    And request { email: '#(Config.customerEmail())', password: '#(Config.customerPassword())' }
    When method post
    Then status 200
    And match response contains read('classpath:karate/schemas/login.json')
    And match response.access_token == '#regex .{20,}'

  Scenario: unknown credentials are rejected with 401
    Given path 'users', 'login'
    And request { email: 'invalid_email@example.com', password: 'qwerty123' }
    When method post
    Then status 401
    And match response.error == 'Unauthorized'
    And match response !contains { access_token: '#notnull' }
