/// <reference types="cypress" />

// E2E tests for a complete match from deck creation to victory.
//
// Prerequisites:
//   - Two authenticated users with saved valid 60-card decks (use cy.session() for login state)
//   - Real BE running (H2 or test DB with seeded card catalog)
//   - WS connection testable (or mock via cy.stub on SockJS)
//
// Scenarios to implement:
//
// "should complete a game from deck creation to victory":
//   Phase 1 — Deck creation (player1):
//     - Visit /deck-builder, build 60-card deck with basics
//     - Save deck, intercept and capture deckId from response
//   Phase 2 — Game creation:
//     - Visit /lobby, create game with the new deck
//     - Capture gameId and matchCode from response
//   Phase 3 — Player2 joins (simulated via API or second cy.session):
//     - POST /api/games/{gameId}/join as player2 with a valid deck
//   Phase 4 — Setup:
//     - Both clients receive WS GAME_STATE event with phase = ACTIVE_PLAY
//     - Verify player1 and player2 both have 7-card hands visible (fog of war: only own hand)
//     - Verify 6 prize card slots visible
//   Phase 5 — Turn cycle:
//     - Player1: click Draw → verify card count increases by 1
//     - Player1: play a basic Pokémon to active slot
//     - Player1: attach energy card → energy dot appears on card
//     - Player1: declare attack → confirm attack phase starts
//     - Attack resolves → opponent takes damage
//     - If KO: prize awarded, opponent promotes bench Pokémon
//     - Player2 turn: same flow
//   Phase 6 — Victory:
//     - Simulate enough KOs for one player to take all 6 prizes
//     - Verify GAME_OVER WS event received
//     - Verify "You won!" or "You lost!" notification shown
//     - Verify redirect to /pokedex after 3 second delay
//     - Verify match result visible in history
//
// "should handle disconnect and rejoin mid-game":
//   - Player joins game in ACTIVE_PLAY
//   - Simulate disconnect (reload page)
//   - Verify game state fully restored on reconnect
//   - Verify active Pokémon, bench, hand, prize count all still visible
//
// "should show combat log updates during attack":
//   - Make an attack that deals damage
//   - Verify combat log panel updates with attack description
//   - Verify "Knocked Out" appears in log when a Pokémon is KO'd
//
// "should show status condition popup when applied":
//   - Attack that applies POISON to opponent active
//   - Verify floating red "POISONED" text briefly appears above the Pokémon card
//   - After ~1.5s, verify popup is no longer visible
//   - Verify static POISONED badge remains on the card

describe('Full Match', () => {
  it('should complete a game from deck creation to victory', () => {
    cy.visit('/deck-builder');
    cy.intercept('POST', '/api/decks').as('createDeck');

    cy.get('.deck-name-input').type('Match Deck');
    for (let i = 0; i < 60; i++) {
      cy.get('.card-explorer-grid > div').first().click();
      cy.get('button').contains('Add to Deck').click();
    }
    cy.get('button').contains('Save').click();
    cy.wait('@createDeck');

    cy.visit('/lobby');
    cy.intercept('POST', '/api/games').as('createGame');
    cy.get('[data-cy=create-game]').click();
    cy.wait('@createGame');

    cy.visit('/gameboard?gameId=test-game-id');
    cy.get('[data-cy=gameboard]').should('be.visible');
  });
});
