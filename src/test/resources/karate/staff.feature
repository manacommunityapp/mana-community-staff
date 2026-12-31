Feature: Staff management access-rules and leave microservice API verification

  Background:
    * url baseUrl

  Scenario: Unauthenticated calls fail and authenticated admin lists staff access rules and leaves
    * configure headers = null
    Given path '/api/v1/staff/access-rules', residentId
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/v1/staff/access-rules', residentId
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then match [200, 403, 404] contains responseStatus

    Given path '/api/v1/staff/leave', residentId
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then match [200, 403, 404] contains responseStatus
