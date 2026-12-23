Feature: Retired navigation items

  Scenario: Tonight replaces the folder and random tiles with video shortcuts
    Given the app is signed in to the Immich server
    Then "bento_tile_FAVORITES" is visible
    And "bento_tile_EVENTS" is visible
    And "bento_tile_FOLDERS" is not visible
    And "bento_tile_RANDOM" is not visible
    And "nav_item_PHOTOS" is not visible
    And "nav_item_PARTNERS" is not visible
