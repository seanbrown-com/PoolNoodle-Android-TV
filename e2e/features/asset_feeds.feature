Feature: Home video shelves

  Scenario Outline: A remote opens each video destination from the navigation rail
    Given the app is signed in to the Immich server
    When I open the "<section>" feed from the navigation rail
    Then "video_<section>" is visible

    Examples:
      | section   |
      | TIMELINE  |
      | RECENT    |
      | SEASONAL  |
      | FAVORITES |
      | EVENTS    |
      | WORDS     |
      | TAGS      |
      | MAP       |
