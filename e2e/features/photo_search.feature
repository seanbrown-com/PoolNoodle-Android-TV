Feature: Smart search on TV

  Scenario: Search offers four content modes
    Given the app is signed in to the Immich server
    When I open Search from the navigation rail
    And I open the search mode menu
    Then "photo_search_mode_CONTEXT" is visible
    And "photo_search_mode_DESCRIPTION" is visible
    And "photo_search_mode_OCR" is visible
    And "photo_search_mode_SPEECH" is visible
    And "photo_search_mode_FILE_NAME" is not visible
    And "photo_search_mode_FOLDER" is not visible

  Scenario: Filter search results by a person picked from the People sheet
    Given the Immich server has a person "Lena" with 2 photos
    And the app is signed in to the Immich server
    When I open Search from the navigation rail
    And I include photos in the results
    And I pick "Lena" in the People filter sheet
    Then the People filter shows "Lena"
    And the photos of "Lena" appear in the search results

  Scenario: Filter search results by a city card picked from the Places sheet
    Given the Immich server has a photo taken in Gdynia
    And the app is signed in to the Immich server
    When I open Search from the navigation rail
    And I include photos in the results
    And I pick the seeded city in the Places filter sheet
    Then the Places filter shows the seeded city
    And the seeded photo appears in the search results
