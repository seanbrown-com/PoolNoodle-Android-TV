Feature: Video timeline

  Scenario: A photo-only library has no dated video results
    Given the Immich server has 6 loose photos
    And the app is signed in to the Immich server
    When I open the "TIMELINE" feed from the navigation rail
    Then "video_TIMELINE" is visible
    And the video timeline has a title and no video results
