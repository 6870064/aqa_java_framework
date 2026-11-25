Feature: /brands write endpoints, a full life cycle
  Create → read → delete → read again, as the admin; the same flow as BrandsWriteTest.
  A brand left by a failed step is deleted in afterScenario.

  Background:
    * url apiUrl
    * def Config = Java.type('config.Config')
    * def auth = call read('classpath:karate/common/login.feature') { email: '#(Config.adminEmail())', password: '#(Config.adminPassword())' }
    * def adminAuth = { Authorization: '#("Bearer " + auth.token)' }
    * def word = 'aqa' + java.util.UUID.randomUUID().toString().replaceAll('-', '').substring(0, 12)
    * def brand = { name: '#(word + " Tools")', slug: '#(word)' }
    * def created = null
    * configure afterScenario =
      """
      function() {
        if (created && created.id) {
          karate.call('classpath:karate/common/delete-brand.feature', { id: created.id, auth: adminAuth });
        }
      }
      """

  Scenario: an admin creates, reads and deletes a brand
    Given path 'brands'
    And headers adminAuth
    And request brand
    When method post
    Then status 201
    And match response == { id: '#string', name: '#(brand.name)', slug: '#(brand.slug)' }
    * def created = response

    Given path 'brands', created.id
    When method get
    Then status 200
    And match response == created

    Given path 'brands', created.id
    And headers adminAuth
    When method delete
    Then status 204
    * def deletedId = created.id
    * def created = null

    Given path 'brands', deletedId
    When method get
    Then status 404

  Scenario: a second brand with a taken slug is rejected with 409
    Given path 'brands'
    And headers adminAuth
    And request brand
    When method post
    Then status 201
    * def created = response

    Given path 'brands'
    And headers adminAuth
    And request { name: 'Another name', slug: '#(brand.slug)' }
    When method post
    Then status 409
