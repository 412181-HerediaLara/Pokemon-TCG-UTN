/// <reference types="cypress" />

// E2E tests for deck builder feature.
//
// Prerequisites:
//   - App running with real BE (or cy.intercept stubs for all API calls)
//   - User logged in (set auth token in localStorage in beforeEach via cy.window())
//   - Card catalog synced (BE seed data loaded)
//
// Scenarios to implement:
//
// "should create a full 60-card deck and save it":
//   - Visit /deck-builder
//   - Type deck name "E2E Test Deck"
//   - Wait for card explorer grid to load (at least 1 card visible)
//   - Add cards to reach 60-card count (mix of Pokémon, Energy, Trainer)
//   - Verify card count indicator shows 60
//   - Click Save → intercept POST /api/decks → verify 201 response
//   - Verify success notification appears
//   - Verify deck appears in saved decks list after navigation back to lobby
//
// "should show validation errors for empty deck":
//   - Visit /deck-builder with no cards added
//   - Click Save
//   - Verify validation message contains "60 cards required" or similar
//   - Verify POST /api/decks is NOT called
//
// "should enforce 4-copy limit per non-basic-energy card":
//   - Add a non-basic Pokémon card 4 times → succeeds
//   - Attempt to add same card a 5th time
//   - Verify card count stays at 4 (button disabled or click ignored)
//   - Verify no error toast (silent cap, UI prevents over-adding)
//
// "should allow unlimited basic energy copies":
//   - Add a basic energy card more than 4 times (e.g., 20 Fire Energy)
//   - Verify deck count increments each time, no cap applied
//   - Verify deck is valid with 20 of the same energy type
//
// "should require at least 1 basic Pokémon to save deck":
//   - Fill deck with 60 non-basic cards (Trainers + Energies only)
//   - Click Save
//   - Verify validation error mentions "at least 1 Basic Pokémon"
//   - Verify POST /api/decks is NOT called
//
// "should display card detail on selection":
//   - Click a card in the explorer
//   - Verify card detail panel shows: name, HP, attacks, type, stage
//   - Verify "Add to Deck" button is enabled
//
// "should remove a card from deck":
//   - Add a Pokémon card to the deck
//   - Locate it in the deck list sidebar
//   - Click remove/decrement button
//   - Verify count decreases by 1

describe('Deck Creation', () => {
  beforeEach(() => {
    cy.visit('/deck-builder');
  });

  it('should create a full 60-card deck and save it', () => {
    cy.intercept('POST', '/api/decks').as('createDeck');

    cy.get('.deck-name-input').type('E2E Test Deck');

    cy.get('.card-explorer-grid > div', { timeout: 10000 }).should('have.length.gt', 0);

    for (let i = 0; i < 60; i++) {
      cy.get('.card-explorer-grid > div').first().click();
      cy.get('button').contains('Add to Deck').click();
    }

    cy.get('[data-cy=card-count]').should('contain', '60');

    cy.get('button').contains('Save').click();
    cy.wait('@createDeck');

    cy.get('.bg-green-950\\/60').should('be.visible');
  });

  it('should show validation errors for empty deck', () => {
    cy.get('button').contains('Save').click();
    cy.get('.validation-message').should('contain', '60');
  });
});
