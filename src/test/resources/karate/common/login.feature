@ignore
Feature: log in and return the access token
  Reusable, not run on its own (@ignore). Call it with the credentials:
  * def auth = call read('classpath:karate/common/login.feature') { email: '...', password: '...' }
  * header Authorization = 'Bearer ' + auth.token

  Scenario: POST /users/login
    Given url apiUrl
    And path 'users', 'login'
    And request { email: '#(email)', password: '#(password)' }
    When method post
    Then status 200
    * def token = response.access_token
