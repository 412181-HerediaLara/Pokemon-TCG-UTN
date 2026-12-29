/// <reference types="cypress" />

// E2E tests for lobby and game setup flow.
//
// Prerequisites:
//   - App running with real BE or cy.intercept stubs
//   - Two browser sessions (or second player simulated via API calls)
//   - Both users logged in with valid decks saved
//
// Scenarios to implement:
//
// "should create a game, get match code, and join":
//   - Player1: visit /lobby, click "Create Game"
//   - Verify POST /api/games called → game created in AWAITING_PLAYERS phase
//   - Verify 6-character match code appears on screen (alphanumeric)
//   - Player2 (second session or API): visit /lobby, enter match code, click "Join"
//   - Verify both players redirected to /gameboard?gameId=...
//   - Verify gameboard shows both player names/avatars
//
// "should display game rooms in lobby":
//   - Load /lobby
//   - Verify open games list loads from GET /api/games (intercept and stub with fixtures)
//   - Verify each room shows: host name, game ID/code, player count (1/2)
//   - Verify "Join" button is present on each open room
//
// "should show game setup phase after both players join":
//   - Both players join game with valid decks
//   - Verify WS event with phase = SETUP received by both clients
//   - Verify setup resolves to ACTIVE_PLAY after mulligan phase completes
//   - Verify each player sees 7 cards in hand (or more if opponent mulliganed)
//   - Verify 6 prize slots visible (count only, not card contents)
//
// "should allow player to rejoin an active game":
//   - Player joins game → game in ACTIVE_PLAY
//   - Player navigates away (visit /pokedex)
//   - Player navigates back to /lobby or /gameboard?gameId=...
//   - Verify game state is fully restored (hand, active, bench visible)
//   - Verify WS reconnection triggers GET /api/games/{id} and correct state broadcast
//
// "should show match code for second player to scan":
//   - After create game, verify match code element has text matching /^[A-Z0-9]{6}$/
//   - Verify copy-to-clipboard button or QR code (if feature exists) is present
//
// "should handle invalid match code gracefully":
//   - Enter non-existent 6-char match code in join input
//   - Click Join
//   - Verify error message (404 game not found) shown to user
//   - Verify no redirect to gameboard
//
// "should cancel a waiting game":
//   - Player1 creates game (AWAITING_PLAYERS)
//   - Player1 clicks Cancel
//   - Verify game transitions to CANCELLED phase
//   - Verify match code no longer joinable by other player

describe('Game Flow', () => {
  beforeEach(() => {
    cy.visit('/lobby');
  });

  it('should create a game, get match code, and join', () => {
    cy.intercept('POST', '/api/games').as('createGame');

    cy.get('[data-cy=create-game]').click();
    cy.wait('@createGame');

    cy.get('[data-cy=match-code]').should('be.visible');
    cy.get('[data-cy=match-code]').invoke('text').should('match', /^[A-Z0-9]{6}$/);
  });

  it('should display game rooms in lobby', () => {
    cy.get('[data-cy=lobby-rooms]').should('exist');
  });
});
