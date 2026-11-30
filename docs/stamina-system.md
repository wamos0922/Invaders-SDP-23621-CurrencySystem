# Stamina system

This document describes the player-facing stamina rules implemented for GOG-11.

## Shared stamina rules

- Maximum stamina: 5.
- Regeneration: 1 stamina every 10 minutes of real time, including while the game is closed.
- Diamond refill: spend 1 in-game diamond to refill stamina to 5; a full bar cannot be refilled.
- Tester mode may bypass stamina restrictions for development and testing.

## Story Mode

- Story Mode consumes 1 stamina for **a new attempt** (New Game, Continue from a checkpoint, level replay, or Play Again after defeat or quitting).
- Continuing directly after a clear costs nothing, even at zero stamina. Lives carry forward without periodic extra lives; normal life pickups still work.
- Each paid attempt starts with 3 base lives. Pause-menu Restart costs 1 stamina, restores full lives and restarts the current level. A failed charge leaves the player paused with their state unchanged.
- Death or quitting ends the paid attempt. The next attempt costs 1 stamina; there is no second charge at death or exit. The last checkpoint remains saved.
- At zero stamina, a new attempt is blocked and the Energy Status popup is shown. Other modes, regeneration and refills are unchanged.

## Endless Mode

- Endless Mode consumes 1 stamina for the entire run.
- Reaching additional waves/levels during that run does not consume more stamina.
- Dying or quitting ends the run. Choosing Play Again starts a new run and consumes another 1 stamina.

## Title menu behaviour

- When stamina is above zero, Story and Endless are displayed normally: white when unselected and green when selected.
- At zero stamina, both entries are disabled visually in the same grey as the `BY GOG` credit, whether selected or unselected.
- Selecting either unavailable mode still opens the Energy Status popup so the player can inspect the regeneration countdown.
- Other title-menu entries remain available at zero stamina.
