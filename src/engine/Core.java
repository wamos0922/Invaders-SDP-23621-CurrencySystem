
package engine;

import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.LayoutManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import engine.soundEngine.SoundManager;
import entity.Ship;
import endless.EndlessCardSelection;
import item.ItemSystem;
import screen.*;
import story.NameEntryPanel;
import story.StoryMusic;

/**
 * Main game loop. Selects a persistent player profile before the title menu.
 * Story Mode and Endless Mode then use that selected profile.
 *
 * IMPORTANT: The profile-folder routing applies to FileManager and
 * LevelRewards. Shop-owned items/equipment/achievements still require
 * separate persistence updates.
 */
public final class Core {
	private static final int WIDTH = 448;
	private static final int HEIGHT = 520;
	private static final int FPS = 60;
	private static final int MAX_LIVES = 3;
	private static final int EXTRA_LIFE_FRECUENCY = 3;
	private static final int NUM_LEVELS = StoryMode.TOTAL_LEVELS;

	public static final double SCALE = readScale();

	private static Frame frame;
	private static Screen currentScreen;
	private static final Logger LOGGER =
			Logger.getLogger(Core.class.getSimpleName());
	private static Handler fileHandler;
	private static ConsoleHandler consoleHandler;
	private static AchievementManager achievementManager;
	private static Ship.ShipType currentShipType =
			Ship.ShipType.STANDARD;

	private static double readScale() {
		try {
			return Math.max(1.0, Math.min(3.0,
					Double.parseDouble(
							System.getProperty("game.scale", "1.5"))));
		} catch (NumberFormatException ex) {
			return 1.5;
		}
	}

	public static void main(String[] args) {
		try {
			LOGGER.setUseParentHandlers(false);

			fileHandler = new FileHandler("log");
			fileHandler.setFormatter(new MinimalFormatter());

			consoleHandler = new ConsoleHandler();
			consoleHandler.setFormatter(new MinimalFormatter());

			LOGGER.addHandler(fileHandler);
			LOGGER.addHandler(consoleHandler);
			LOGGER.setLevel(Level.ALL);
		} catch (Exception ex) {
			ex.printStackTrace();
		}

		frame = new Frame(WIDTH, HEIGHT, SCALE);
		DrawManager.getInstance().setFrame(frame);

		int width = frame.getWidth();
		int height = frame.getHeight();

		// Profile selection is the first menu after launch.
		StorySaveManager.Slot selectedProfile = chooseOrCreateProfile();

		if (selectedProfile == null) {
			shutdownAndClose();
			return;
		}

		try {
			ProfileSession.activate(selectedProfile);
		} catch (IOException ex) {
			showSaveError("Could not activate player profile", ex);
			shutdownAndClose();
			return;
		}

		SoundManager.getInstance().loadProfileVolumes();
		StoryMode.setPlayerName(selectedProfile.storyName);

		int startLevel = Integer.getInteger("game.startLevel", 1);

		if (startLevel < 1 || startLevel > NUM_LEVELS) {
			startLevel = 1;
		}

		int returnCode = startLevel == 1
				? 1
				: (EndlessMode.isEnabled() ? 8 : 2);

		do {
			GameState gameState = new GameState(
					startLevel, 0, MAX_LIVES, 0, 0, 0);

			switch (returnCode) {
				case 1:
					StoryMusic.stop();
					currentScreen =
							new TitleScreen(width, height, FPS);

					LOGGER.info(
							"Starting title screen for "
									+ selectedProfile.name);

					returnCode = frame.setScreen(currentScreen);
					break;

				case TitleScreen.PROFILE_BACK_CODE: {
					StoryMusic.stop();
					SoundManager.getInstance().stopBgm();
					ProfileSession.leaveForSelection();
					getInputManager().releaseAll();
					selectedProfile = chooseOrCreateProfile();
					if (selectedProfile == null) {
						returnCode = 0;
						break;
					}
					try {
						ProfileSession.activate(selectedProfile);
					} catch (IOException ex) {
						showSaveError("Could not activate player profile", ex);
						returnCode = TitleScreen.PROFILE_BACK_CODE;
						break;
					}
					SoundManager.getInstance().setMuted(false);
					SoundManager.getInstance().loadProfileVolumes();
					StoryMode.setPlayerName(selectedProfile.storyName);
					startLevel = 1;
					returnCode = 1;
					break;
				}

				case StoryOptionsPanel.CODE: {
					StorySaveManager.Slot slot = ProfileSession.getActive();
					StoryOptionsPanel.Choice choice = StoryOptionsPanel.showIn(frame, slot);
					if (choice == StoryOptionsPanel.Choice.BACK || slot == null) {
						returnCode = PlayScreen.CODE;
						break;
					}
					// Pending panels may be watched without stamina; gameplay still charges below.
					if (!StoryRun.canEnter(choice == StoryOptionsPanel.Choice.CONTINUE, slot,
							() -> StaminaManager.getInstance().canStartRun())) {
						currentScreen = new TitleScreen(width, height, FPS, true);
						returnCode = frame.setScreen(currentScreen);
						break;
					}
					if (choice.replayLevel > 0) {
						// Validate again in Core, not just in the UI.
						if (StorySaveManager.canReplay(slot, choice.replayLevel)) {
							GameState replay = StoryRun.tryStart(
									new GameState(choice.replayLevel, 0, MAX_LIVES, 0, 0, 0),
									() -> StaminaManager.getInstance().tryConsumeForRun());
							if (replay == null) {
								currentScreen = new TitleScreen(width, height, FPS, true);
								returnCode = frame.setScreen(currentScreen);
								break;
							}
							playStoryReplay(slot, replay, width, height);
						}
						returnCode = StoryOptionsPanel.CODE;
						break;
					}
					if (choice == StoryOptionsPanel.Choice.NEW_GAME) {
						try {
							// Reset only Story progression, retaining profile identity and any
							// unbanked legacy diamonds. The wallet and reward ledger are separate.
							GameState fresh = new GameState(1, 0, MAX_LIVES, 0, 0,
									slot.diamonds, 0, 0);
							ProfileSession.updateCheckpoint(StorySaveManager.resetStory(slot, fresh));
						} catch (IOException ex) {
							showSaveError("Could not start a new Story game", ex);
							returnCode = 1;
							break;
						}
					}
					// An explicit menu selection uses the active checkpoint, not a launch override.
					startLevel = 1;
					returnCode = 2;
					break;
				}

				case 2:
				case 8:

					boolean endless = returnCode == 8;
					StorySaveManager.Slot activeSave = ProfileSession.getActive();
					// A completed Story returns to its in-game menu, not a Swing dialog.
					if (!endless && startLevel == 1 && activeSave != null && activeSave.completed) {
						returnCode = StoryOptionsPanel.CODE;
						break;
					}
					// Only loading a pending Story cutscene bypasses the early energy check.
					// StoryRun.tryStart still charges for gameplay after the panels finish.
					if (!StoryRun.canEnter(!endless && startLevel == 1, activeSave,
							() -> StaminaManager.getInstance().canStartRun())) {
						currentScreen = new TitleScreen(width, height, FPS, true);
						returnCode = frame.setScreen(currentScreen);
						break;
					}
					EndlessMode.setEnabled(endless);
					// Card selection replaces the old five-wave checkpoint popup.
					// GOG-141 banks Endless diamonds once, when the run ends.
					if (endless) {
						EndlessCardSelection.install(frame, width, height, FPS);
					}
					// Equip this mode's items for the run (GOG-50).
					ItemSystem.setRunEquipment(ItemLoadout.getInstance()
							.getEquipped(endless ? ItemLoadout.Mode.ENDLESS
									: ItemLoadout.Mode.STORY));

					LOGGER.info(endless
							? "Starting Endless Mode"
							: "Starting Story Mode");

					if (!endless && startLevel == 1) {
						if (activeSave == null) {
							returnCode = 1;
							break;
						}

						StoryMode.setPlayerName(activeSave.storyName);

						// Resume the last unfinished milestone before gameplay or legacy repair.
						if (activeSave.pendingCutscene != 0) {
							try {
								activeSave = finishPendingStory(activeSave, width, height);
							} catch (IOException ex) {
								showSaveError("Story panels remain pending", ex);
								returnCode = 1;
								break;
							}
						}

						// Repair old incomplete Level 41 checkpoints.
						if (activeSave.level == NUM_LEVELS + 1
								&& !activeSave.completed) {
							try {
								activeSave =
										repairOldLevel41Save(activeSave);

								ProfileSession.updateCheckpoint(
										activeSave);
							} catch (IOException ex) {
								showSaveError(
										"Could not repair the Level 41 checkpoint",
										ex);

								returnCode = 1;
								break;
							}
						}

						if (activeSave.completed) {
							returnCode = StoryOptionsPanel.CODE;
							break;
						}

						if (activeSave.level < 1
								|| activeSave.level > NUM_LEVELS) {
							JOptionPane.showMessageDialog(
									frame,
									"Invalid Story Mode checkpoint: Level "
											+ activeSave.level);

							returnCode = 1;
							break;
						}

						// Only a new or unfinished introduction needs the prologue and tutorial.
						if (activeSave.level == 1 && !activeSave.introComplete) {
							boolean started = StoryMode.startStory(
									frame, width, height, FPS);

							if (!started) {
								returnCode = 1;
								break;
							}
							try {
								activeSave = StorySaveManager.completeIntro(activeSave, StoryMode.getPlayerName());
								ProfileSession.updateCheckpoint(activeSave);
							} catch (IOException ex) {
								showSaveError("Could not save the completed tutorial", ex);
								returnCode = 1;
								break;
							}
						}

						gameState = activeSave.toGameState();

						// Bank diamonds preserved in older checkpoints.
						if (gameState.getPendingDiamonds() > 0) {
							GameState settled = bankStoryDiamonds(gameState);

							if (settled.getPendingDiamonds() == 0) {
								try {
									activeSave = StorySaveManager.checkpoint(
											activeSave, settled, false);
									ProfileSession.updateCheckpoint(activeSave);
									gameState = settled;
								} catch (IOException ex) {
									showSaveError(
											"Could not save migrated Story diamonds", ex);
									returnCode = 1;
									break;
								}
							} else {
								showSaveError(
										"Could not bank old Story diamonds",
										new IOException("Please check whether your save folder is writable."));
								returnCode = 1;
								break;
							}
						}

					} else if (endless && startLevel == 1) {
						currentScreen =
								new TutorialScreen(width, height, FPS);

						returnCode = frame.setScreen(currentScreen);

						if (returnCode != 2) {
							break;
						}
					}

					// Endless charges once for the whole run (unchanged).
					if (endless && !StaminaManager.getInstance().tryConsumeForRun()) {
						LOGGER.info("Endless run blocked: stamina could not be consumed.");
						currentScreen = new TitleScreen(width, height, FPS, true);
						returnCode = frame.setScreen(currentScreen);
						break;
					}

					// GOG-113: charge once for a new Story attempt. Successful
					// level transitions never spend energy or reset lives.
					if (!endless) {
						GameState attempt = StoryRun.tryStart(gameState,
								() -> StaminaManager.getInstance().tryConsumeForRun());
						if (attempt == null) {
							currentScreen = new TitleScreen(width, height, FPS, true);
							returnCode = frame.setScreen(currentScreen);
							break;
						}
						gameState = attempt;
					}

					boolean exitStoryAfterClear = false;
					// Endless pays the whole run at the end (GOG-141).
					int endlessFirstWave = gameState.getLevel();
					if (endless)
						getAchievementManager().recordEndlessRunStarted(); // GOG-143
					int walletAtStart = DiamondManager.getInstance()
							.getDiamonds();

					do {
						int currentLevel = gameState.getLevel();

						// Only Endless keeps the periodic extra life; Story carries lives.
						boolean bonusLife = endless &&
								currentLevel
										% EXTRA_LIFE_FRECUENCY == 0
										&& gameState.getLivesRemaining()
										< MAX_LIVES;

						GameSettings settings;

						if (endless) {
							settings =
									EndlessMode.getSettings(currentLevel);
						} else {
							settings =
									StoryMode.getSettings(currentLevel);

							LOGGER.info(
									"Story Mode - Chapter "
											+ StoryMode.getChapter(
											currentLevel)
											+ ", Level "
											+ currentLevel);
						}

						currentScreen = new GameScreen(
								gameState,
								settings,
								bonusLife,
								width,
								height,
								FPS);

						frame.setScreen(currentScreen);

						GameState result =
								((GameScreen) currentScreen)
										.getGameState();

						int clearedLevel = result.getLevel();
						int coinsThisLevel = Math.max(0, result.getCoinsCollected() - gameState.getCoinsCollected());

						boolean clearedAlive = ((GameScreen) currentScreen).didClearLevel();

						gameState = new GameState(
								result.getLevel() + 1,
								result.getScore(),
								clearedAlive ? result.getLivesRemaining() : 0,
								result.getBulletsShot(),
								result.getShipsDestroyed(),
								result.getPendingDiamonds(),
								result.getLevelsCompletedRun(),
								result.getCoinsCollected());

						// GOG-187: Quit to menu ends the run, after counting a
						// level that was already cleared.
						boolean quitToMenu = ((GameScreen) currentScreen)
								.didQuitToMenu();

						if (endless) {
							// Preserve the existing Endless Mode logic.
							if (clearedAlive) {
								gameState =
										EndlessMode.fireLevelCleared(
												gameState,
												clearedLevel);
							}
							if (quitToMenu)
								break;
						} else {
							if (clearedAlive) {
								// Permanently bank Story Mode diamonds.
								int diamondsThisLevel =
										gameState.getPendingDiamonds();

								gameState =
										bankStoryDiamonds(gameState);

								if (gameState.getPendingDiamonds() != 0) {
									showSaveError(
											"Story reward could not be saved",
											new IOException(
													"Could not bank the cleared "
															+ "level's diamonds. "
															+ "Please check your save directory."));

									exitStoryAfterClear = true;
									break;
								}

								// Level 40 is special: finish its ending before its reward.
								boolean finalStoryLevel = clearedLevel == NUM_LEVELS;
								LevelRewards.Reward bonus = finalStoryLevel ? null : LevelRewards.claim(clearedLevel);

								// Save progression and any pending story panels before playback.
								if (activeSave == null) {
									showSaveError(
											"Missing Story profile",
											new IOException(
													"No active Story checkpoint "
															+ "was selected."));

									exitStoryAfterClear = true;
									break;
								}

								try {
									activeSave = StorySaveManager.checkpointAfterClear(activeSave, gameState, clearedLevel);
									ProfileSession.updateCheckpoint(activeSave);
									if (finalStoryLevel) {
										PendingStoryResult ending = finishPendingStory(activeSave, width, height, false);
										activeSave = ending.slot();
										bonus = ending.reward();
									}
								} catch (IOException ex) {
									showSaveError(
											"Auto-save or ending failed", ex);

									exitStoryAfterClear = true;
									break;
								}

								// Story Mode completion screen.
								currentScreen =
										new StoryLevelCompleteScreen(
												width,
												height,
												FPS,
												clearedLevel,
												diamondsThisLevel, coinsThisLevel, bonus, activeSave);

								frame.setScreen(currentScreen);

								// Remember Continue/Exit, but still play post-level
								// story panels even if the player chooses Exit.
								boolean choseExit =
										((StoryLevelCompleteScreen)
												currentScreen).didExit();

								// Normal milestone panels still run AFTER Level Completed, even on Exit.
								if (!finalStoryLevel && activeSave.pendingCutscene != 0) {
									try {
										activeSave = finishPendingStory(activeSave, width, height);
									} catch (IOException ex) {
										showSaveError("Story panels remain pending", ex);
										exitStoryAfterClear = true;
										break;
									}
								}

								if (choseExit || quitToMenu) {
									exitStoryAfterClear = true;
									break;
								}
							}

							// Dying or quitting within a level
							// leaves the previous checkpoint intact.
						}

					} while (
							gameState.getLivesRemaining() > 0
									&& (endless
									|| gameState.getLevel() <= NUM_LEVELS));

					if (!endless && exitStoryAfterClear) {
						returnCode = 1;
						break;
					}

					// Endless banks every diamond of the run, even after
					// dying (GOG-141); story already banked per level.
					if (endless) {
						gameState = EndlessRunSummary.bankPending(gameState);
						// Card upgrades are temporary and end with this Endless run (GOG-9).
						EndlessCardSelection.reset();
						EndlessRunSummary summary = EndlessRunSummary.of(
								gameState, endlessFirstWave, walletAtStart);
						LOGGER.info("Endless run over: wave "
								+ summary.getLastWaveCleared() + ", "
								+ summary.getBossesBeaten() + " bosses, "
								+ summary.getDiamondsBanked()
								+ " diamonds banked.");
						// Best wave record, then hooks such as endless
						// achievements (GOG-142).
						boolean newBest = EndlessBestWave.record(
								summary.getLastWaveCleared() + 1);
						// Best score before this run; the score screen
						// saves it under the profile name (GOG-158).
						int bestScoreBefore = EndlessHighScores.best();
						boolean newBestScore =
								summary.getScore() > bestScoreBefore;
						EndlessMode.fireRunEnded(summary);
						// Show the run's result before the score screen.
						currentScreen = new EndlessSummaryScreen(width,
								height, FPS, summary, EndlessBestWave.get(),
								newBest, Math.max(bestScoreBefore,
										summary.getScore()), newBestScore);
						frame.setScreen(currentScreen);
					} else {
						gameState = withPendingDiamonds(gameState, 0);
					}

					LOGGER.info(
							"Starting score screen with score "
									+ gameState.getScore());

					currentScreen = new ScoreScreen(
							width,
							height,
							FPS,
							gameState,
							endless);

					returnCode = frame.setScreen(currentScreen);

					if (endless && returnCode == 2) {
						returnCode = 8;
					}
					break;

				case 4:
					currentScreen =
							new SettingsScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case 5:
					currentScreen =
							new ShopScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case 6:
					currentScreen =
							new AchievementsScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case 7:
					currentScreen =
							new ShipSelectScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case PlayScreen.CODE:
					// Play tab: Story, Endless, Challenges and Shard Space.
					currentScreen = new PlayScreen(width, height, FPS);
					returnCode = frame.setScreen(currentScreen);
					if (returnCode == PlayScreen.SHARD_SPACE)
						returnCode = runShardSpace(width, height);
					break;

				case ChallengeMenuScreen.CODE:
					// Challenges menu: daily (GOG-102) and weekly (GOG-44).
					returnCode = runChallenges(width, height);
					break;

				case ItemsScreen.CODE:
					// Items page, opened from Customize (GOG-50).
					currentScreen =
							new ItemsScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case ConverterScreen.CODE:
					// Shard converter, opened from the skill tree (GOG-52).
					currentScreen =
							new ConverterScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				case SkillTreeScreen.CODE:
					// Skill tree page, opened from Customize (GOG-51).
					currentScreen =
							new SkillTreeScreen(width, height, FPS);

					returnCode = frame.setScreen(currentScreen);
					break;

				default:
					LOGGER.warning(
							"Unknown return code " + returnCode);

					returnCode = 1;
					break;
			}

		} while (returnCode != 0);

		shutdownAndClose();
		System.exit(0);
	}

	/** Discard only in-memory player data; persisted progress remains intact. */
	static void clearProfileCache() {
		achievementManager = null;
		currentShipType = Ship.ShipType.STANDARD;
		currentScreen = null;
		EndlessMode.setEnabled(false);
		DailyChallenge.setRunning(false);
	}

	private static void shutdownAndClose() {
		if (fileHandler != null) {
			fileHandler.flush();
			fileHandler.close();
			fileHandler = null;
		}

		if (consoleHandler != null) {
			consoleHandler.flush();
			consoleHandler.close();
			consoleHandler = null;
		}

		ProfileSession.resetForShutdown();

		if (frame != null) {
			frame.dispose();
		}
	}

	// =========================================
	// PROFILE SELECTOR / NAME ENTRY
	// =========================================

	private static StorySaveManager.Slot chooseOrCreateProfile() {
		while (true) {
			ProfileMenuPanel.Choice choice =
					chooseProfileMenu();

			if (choice == null) {
				return null;
			}

			if (!choice.newGame) {
				return choice.slot;
			}

			String name = requestProfileName();

			if (name == null) {
				continue;
			}

			try {
				return StorySaveManager.create(name);
			} catch (IOException ex) {
				showSaveError(
						"Could not create profile", ex);
			}
		}
	}

	private static ProfileMenuPanel.Choice chooseProfileMenu() {
		if (SwingUtilities.isEventDispatchThread()) {
			throw new IllegalStateException(
					"Must run from the game thread");
		}

		CountDownLatch done = new CountDownLatch(1);

		AtomicReference<ProfileMenuPanel.Choice> chosen =
				new AtomicReference<>();

		SwingUtilities.invokeLater(() -> {
			Container content = frame.getContentPane();
			LayoutManager previous = content.getLayout();

			ProfileMenuPanel panel = new ProfileMenuPanel(choice -> {
				chosen.set(choice);

				content.removeAll();
				content.setLayout(previous);
				content.revalidate();
				content.repaint();

				frame.requestFocusInWindow();
				done.countDown();
			});

			content.removeAll();
			content.setLayout(new BorderLayout());
			content.add(panel, BorderLayout.CENTER);
			content.revalidate();
			content.repaint();
			panel.requestFocusInWindow();

			// CI FIX:
			// The profile selection screen now appears before
			// the main title screen. Log successful startup.
			LOGGER.info("Starting profile selection screen.");
		});

		await(done, "Profile selection interrupted");

		return chosen.get();
	}

	private static String requestProfileName() {
		if (SwingUtilities.isEventDispatchThread()) {
			throw new IllegalStateException(
					"Must run from the game thread");
		}

		CountDownLatch done = new CountDownLatch(1);

		AtomicReference<String> chosen =
				new AtomicReference<>();

		SwingUtilities.invokeLater(() -> {
			Container content = frame.getContentPane();
			LayoutManager previous = content.getLayout();

			NameEntryPanel panel = new NameEntryPanel(name -> {
				chosen.set(name);

				content.removeAll();
				content.setLayout(previous);
				content.revalidate();
				content.repaint();

				frame.requestFocusInWindow();
				done.countDown();
			});

			content.removeAll();
			content.setLayout(new BorderLayout());
			content.add(panel, BorderLayout.CENTER);
			content.revalidate();
			content.repaint();
			// NameEntryPanel requests focus for its text field after installation.
		});

		await(done, "Profile name entry interrupted");

		return chosen.get();
	}

	private static void await(
			CountDownLatch done,
			String message) {

		try {
			done.await();
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(message, ex);
		}
	}

	private static void showSaveError(
			String label,
			IOException ex) {

		LOGGER.warning(
				label + ": " + ex.getMessage());

		try {
			SwingUtilities.invokeAndWait(() ->
					JOptionPane.showMessageDialog(
							frame,
							label + ": " + ex.getMessage(),
							"Profile Save Error",
							JOptionPane.ERROR_MESSAGE));
		} catch (Exception ignored) {
			// Error already logged.
		}
	}

	/** Replay is a separate, temporary run: no save, reward ledger or score screen. */
	private static void playStoryReplay(StorySaveManager.Slot slot, GameState initial,
			int width, int height) {
		EndlessMode.setEnabled(false);
		ItemSystem.setRunEquipment(ItemLoadout.getInstance().getEquipped(ItemLoadout.Mode.STORY));
		StoryMode.setPlayerName(slot.storyName);
		int lastUnlocked = StoryReplay.lastUnlocked(slot.level, slot.completed);
		StoryReplay.run(() -> {
			ItemSystem.resetRun();
			try {
				GameState replay = initial;
				while (replay != null) {
					int level = replay.getLevel();
					GameScreen game = new GameScreen(replay, StoryMode.getSettings(level),
							false, width, height, FPS);
					currentScreen = game;
					frame.setScreen(game);
					if (!game.didClearLevel()) break;
					GameState next = StoryReplay.next(game.getGameState(), lastUnlocked);
					// The true ending still precedes the final in-game results.
					if (level == NUM_LEVELS) StoryMode.onLevelCompleted(frame, level);
					StoryLevelCompleteScreen results = StoryLevelCompleteScreen.forReplay(
							width, height, FPS, level, next == null ? 0 : next.getLevel());
					currentScreen = results;
					frame.setScreen(results);
					if (results.didExit() || game.didQuitToMenu()) break;
					if (level != NUM_LEVELS) StoryMode.onLevelCompleted(frame, level);
					replay = next;
				}
			} finally {
				ItemSystem.resetRun();
				StoryMusic.stop();
				SoundManager.getInstance().stopBgm();
				getInputManager().releaseAll();
			}
		});
	}

	/** Recover interrupted endings using the normal in-game completion screen. */
	private static StorySaveManager.Slot finishPendingStory(StorySaveManager.Slot slot,
			int width, int height) throws IOException {
		return finishPendingStory(slot, width, height, true).slot();
	}

	private record PendingStoryResult(StorySaveManager.Slot slot, LevelRewards.Reward reward) { }

	/** Normal clears combine the actual awarded bonus into the results screen. */
	private static PendingStoryResult finishPendingStory(StorySaveManager.Slot slot,
			int width, int height, boolean showRecoveryReward) throws IOException {
		int level = slot.pendingCutscene;
		if (level == 0) return new PendingStoryResult(slot, null);
		LevelRewards.Reward reward = null;
		try {
			StoryMode.onLevelCompleted(frame, level);
			// Preserve ending-before-reward and the existing first-clear ledger.
			if (level == NUM_LEVELS) {
				reward = LevelRewards.claim(level);
			}
		} catch (RuntimeException ex) {
			StoryMusic.stop();
			throw new IOException("Could not finish Story panels for Level " + level, ex);
		}
		StorySaveManager.Slot updated = StorySaveManager.completeCutscene(slot);
		ProfileSession.updateCheckpoint(updated);
		if (showRecoveryReward && level == NUM_LEVELS) {
			currentScreen = new StoryLevelCompleteScreen(width, height, FPS,
					level, 0, 0, reward, updated);
			frame.setScreen(currentScreen);
		}
		return new PendingStoryResult(updated, reward);
	}

	/**
	 * Repairs old incomplete Level 41 checkpoints.
	 */
	private static StorySaveManager.Slot repairOldLevel41Save(
			StorySaveManager.Slot slot) throws IOException {

		if (slot.cleared < 1
				|| slot.cleared >= NUM_LEVELS) {
			throw new IOException(
					"Cannot infer the correct Story level from this save "
							+ "(cleared=" + slot.cleared + "). "
							+ "Make a backup and edit saves/story/"
							+ slot.id + ".properties manually.");
		}

		Path original = Paths.get(
				"saves",
				"story",
				slot.id + ".properties");

		Path backup = Paths.get(
				"saves",
				"story",
				slot.id + ".before-level41-fix.bak");

		if (!Files.isRegularFile(original)) {
			throw new IOException(
					"Missing save file: " + original);
		}

		if (!Files.exists(backup)) {
			Files.copy(original, backup);
		}

		int resumeLevel = slot.cleared + 1;

		GameState repaired = new GameState(
				resumeLevel,
				slot.score,
				Math.max(1, slot.lives),
				slot.bullets,
				slot.kills,
				slot.diamonds,
				slot.cleared,
				slot.coins);

		StorySaveManager.Slot result =
				StorySaveManager.checkpoint(
						slot,
						repaired,
						false);

		LOGGER.warning(
				"Repaired invalid Level 41 save for "
						+ slot.name
						+ ": resume at Level "
						+ resumeLevel);

		JOptionPane.showMessageDialog(
				frame,
				"An older cash-out bug saved Level 41.\n"
						+ "Your save was repaired to Level "
						+ resumeLevel
						+ ".\n"
						+ "A backup of the original save was created.",
				"Story Save Repaired",
				JOptionPane.INFORMATION_MESSAGE);

		return result;
	}

	/**
	 * Copies GameState while changing pending diamonds.
	 */
	private static GameState withPendingDiamonds(
			GameState state,
			int pending) {

		return new GameState(
				state.getLevel(),
				state.getScore(),
				state.getLivesRemaining(),
				state.getBulletsShot(),
				state.getShipsDestroyed(),
				pending,
				state.getLevelsCompletedRun(),
				state.getCoinsCollected());
	}

	/**
	 * Permanently banks diamonds from cleared Story levels.
	 */
	private static GameState bankStoryDiamonds(
			GameState state) {

		int pending = state.getPendingDiamonds();

		if (pending <= 0) {
			return state;
		}

		// GOG-179: if the wallet can't be saved, the diamonds are kept
		// and banked on a later retry instead of being lost.
		if (DiamondManager.getInstance().bank(pending)
				== DiamondManager.BankResult.BANKED)
			LOGGER.info("Story level complete: banked " + pending
					+ " diamonds.");
		else
			LOGGER.warning("Story level complete: could not save " + pending
					+ " diamonds, kept them to bank later.");

		return withPendingDiamonds(state, 0);
	}

	private static void showLevelReward(
			int clearedLevel,
			int width,
			int height, LevelRewards.Reward reward) {

		if (reward == null) {
			return;
		}

		currentScreen = new LevelRewardScreen(
				width,
				height,
				FPS,
				clearedLevel,
				reward);

		frame.setScreen(currentScreen);
	}

	/**
	 * Shows the challenges menu and plays the daily (GOG-102) or weekly
	 * (GOG-44) challenge the player picks, then its results screen. Uses
	 * no stamina and never touches story saves or story rewards.
	 *
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @return Next screen code: the challenges menu again after a run, or
	 *         the Play tab.
	 */
	private static int runChallenges(final int width, final int height) {
		// Daily and weekly shard rewards, once per day / week (GOG-46).
		ChallengeRewards.install();
		currentScreen = new ChallengeMenuScreen(width, height, FPS);
		int choice = frame.setScreen(currentScreen);
		boolean weekly = choice == ChallengeMenuScreen.PLAY_WEEKLY;
		// Back goes to the Play tab (or the title, if the window closes).
		if (!weekly && choice != ChallengeMenuScreen.PLAY_DAILY)
			return choice;

		SoundManager.getInstance().stopBgm();
		EndlessMode.setEnabled(false);
		// Fresh items, not the previous run's (GOG-110).
		DailyChallenge.startFreshItemRun(ItemLoadout.getInstance()
				.getEquipped(ItemLoadout.Mode.STORY));

		LocalDate day = LocalDate.now();
		// The bosses are a surprise, picked again each attempt (GOG-47).
		List<DailyChallenge.Stage> stages = DailyChallenge.withRandomBosses(
				weekly ? WeeklyChallenge.stagesFor(day)
						: DailyChallenge.stagesFor(day),
				new java.util.Random());
		StringBuilder bosses = new StringBuilder();
		for (DailyChallenge.Stage stage : stages)
			if (stage.isBoss())
				bosses.append(" act ").append(stage.getAct());
		LOGGER.info("Starting " + (weekly ? "weekly" : "daily")
				+ " challenge for " + day + ", bosses:" + bosses);

		GameState state = new GameState(stages.get(0).getLevel(), 0,
				MAX_LIVES, 0, 0, 0);
		int stagesCleared = 0;
		DailyChallenge.setRunning(true);
		try {
			for (int i = 0; i < stages.size(); i++) {
				DailyChallenge.Stage stage = stages.get(i);
				// No life back before the bosses any more: they are
				// nerfed instead (GOG-47).
				int lives = state.getLivesRemaining();
				DailyChallenge.setStage(i + 1, stages.size(),
						stage.isBoss()); // HUD wave order (GOG-156)
				// Challenges pay shards, not story diamonds: pending
				// diamonds are dropped between stages.
				state = new GameState(stage.getLevel(), state.getScore(),
						lives, state.getBulletsShot(),
						state.getShipsDestroyed(), 0,
						state.getLevelsCompletedRun(),
						state.getCoinsCollected());
				currentScreen = new GameScreen(state,
						StoryMode.getSettings(stage.getLevel()), false,
						width, height, FPS);
				frame.setScreen(currentScreen);
				state = ((GameScreen) currentScreen).getGameState();
				if (!((GameScreen) currentScreen).didClearLevel())
					break;
				stagesCleared++;
				// GOG-187: Quit to menu after a clear ends the challenge.
				if (((GameScreen) currentScreen).didQuitToMenu())
					break;
			}
		} finally {
			DailyChallenge.setRunning(false);
		}

		boolean cleared = stagesCleared == stages.size();
		ShardReward.takeLastPaid(); // nothing left over from before
		String reward = !cleared ? null
				: weekly ? WeeklyChallenge.payReward(day)
						: DailyChallenge.payReward(day);
		int[] paidShards = ShardReward.takeLastPaid();
		LOGGER.info((weekly ? "Weekly" : "Daily") + " challenge "
				+ (cleared ? "cleared" : "failed") + ": " + stagesCleared
				+ "/" + stages.size() + " stages.");

		currentScreen = new ChallengeResultScreen(width, height, FPS,
				weekly, cleared, stagesCleared, stages.size(),
				state.getScore(), reward);
		// Paid shards show as boxes; "already claimed" stays as text.
		((ChallengeResultScreen) currentScreen).setRewardShards(paidShards);
		frame.setScreen(currentScreen);
		return ChallengeMenuScreen.CODE;
	}

	/**
	 * Shows the Shard Space menu (GOG-49) and plays the mode the player
	 * picks: {@link ShardSpace#WAVES} waves and the boss, then its results.
	 * Each run uses one of the day's Shard Space plays, not stamina, and
	 * never touches story saves or story rewards.
	 *
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @return The Play tab code, when the player goes back.
	 */
	private static int runShardSpace(final int width, final int height) {
		ShardSpace progress = ShardSpace.getInstance();
		while (true) {
			ShardSpaceScreen menu = new ShardSpaceScreen(width, height, FPS,
					progress);
			currentScreen = menu;
			if (frame.setScreen(currentScreen) != ShardSpaceScreen.PLAY)
				return PlayScreen.CODE;
			ShardSpace.Mode mode = menu.getChosenMode();
			LocalDate day = LocalDate.now();
			// The play is used now, so quitting the run doesn't refund it.
			if (!progress.startPlay(mode, day))
				continue;

			SoundManager.getInstance().stopBgm();
			EndlessMode.setEnabled(false);
			ItemSystem.setRunEquipment(ItemLoadout.getInstance()
					.getEquipped(ItemLoadout.Mode.STORY));
			List<DailyChallenge.Stage> stages = ShardSpace.stagesFor(mode);
			LOGGER.info("Starting " + mode.getTitle());

			GameState state = new GameState(stages.get(0).getLevel(), 0,
					MAX_LIVES, 0, 0, 0);
			int stagesCleared = 0;
			// Both flags: isRunning() skips story-only achievements, and
			// activeMode() picks the Shard Space boss, enemies, background.
			DailyChallenge.setRunning(true);
			ShardSpace.setActiveMode(mode);
			try {
				for (int i = 0; i < stages.size(); i++) {
					DailyChallenge.Stage stage = stages.get(i);
					DailyChallenge.setStage(i + 1, stages.size(),
							stage.isBoss()); // HUD wave order (GOG-156)
					state = new GameState(stage.getLevel(), state.getScore(),
							state.getLivesRemaining(), state.getBulletsShot(),
							state.getShipsDestroyed(), 0,
							state.getLevelsCompletedRun(),
							state.getCoinsCollected());
					currentScreen = new GameScreen(state,
							StoryMode.getSettings(stage.getLevel()), false,
							width, height, FPS);
					frame.setScreen(currentScreen);
					state = ((GameScreen) currentScreen).getGameState();
					if (!((GameScreen) currentScreen).didClearLevel())
						break;
					stagesCleared++;
					// GOG-187: Quit to menu after a clear ends the run.
					if (((GameScreen) currentScreen).didQuitToMenu())
						break;
				}
			} finally {
				ShardSpace.setActiveMode(null);
				DailyChallenge.setRunning(false);
			}

			boolean cleared = stagesCleared == stages.size();
			ShardReward.takeLastPaid(); // nothing left over from before
			String reward = progress.finishRun(mode, stagesCleared,
					stages.size(), skilltree.ShardWallet.getInstance(),
					ShardReward.playerFactor(), new java.util.Random());
			LOGGER.info(mode.getTitle() + (cleared ? " cleared: " + reward
					: " failed: " + stagesCleared + "/" + stages.size()));

			currentScreen = new ChallengeResultScreen(width, height, FPS,
					mode.getRarity().getDisplayName(), "Plays left today: "
							+ progress.playsLeft(day) + " / "
							+ ShardSpace.PLAYS_PER_DAY,
					cleared, stagesCleared, stages.size(), state.getScore(),
					reward);
			// The results keep the mode's Shard Space background.
			((ChallengeResultScreen) currentScreen).setBackground(
					ShardSpaceBackgrounds.forMenu(mode));
			((ChallengeResultScreen) currentScreen).setRewardShards(
					ShardReward.takeLastPaid());
			frame.setScreen(currentScreen);
		}
	}

	private Core() {
	}

	public static Logger getLogger() {
		return LOGGER;
	}

	public static DrawManager getDrawManager() {
		return DrawManager.getInstance();
	}

	public static InputManager getInputManager() {
		return InputManager.getInstance();
	}

	public static FileManager getFileManager() {
		return FileManager.getInstance();
	}

	public static synchronized AchievementManager getAchievementManager() {
		if (achievementManager == null) {
			achievementManager = new AchievementManager();

			java.util.Set<String> roster =
					new java.util.HashSet<>();

			for (Ship.ShipType type : Ship.ShipType.values()) {
				roster.add(getShipId(type));
			}

			achievementManager.configureLevel10Ships(roster);
		}

		return achievementManager;
	}

	public static String getSelectedShipId() {
		return getShipId(getSelectedShipType());
	}

	public static String getShipId(
			Ship.ShipType type) {

		switch (type) {
			case STANDARD:
				return AchievementManager.STARTER_SHIP_ID;

			case FAST_MOVE:
				return "fast_move";

			case TWO_WAY:
				return "two_way";

			case FAST_ATTACK:
				return "fast_attack";

			case BIG_BULLET:
				return "big_bullet";

			default:
				throw new IllegalArgumentException(
						"Unknown ship type: " + type);
		}
	}

	public static Ship.ShipType getSelectedShipType() {
		return PurchaseManager.getInstance()
				.getSelectedShip();
	}

	public static void setSelectedShipType(
			Ship.ShipType type) {

		if (type != null) {
			PurchaseManager.getInstance()
					.selectShip(type);
		}
	}

	public static int getNumLevels() {
		return NUM_LEVELS;
	}

	public static Cooldown getCooldown(
			int milliseconds) {

		return new Cooldown(milliseconds);
	}

	public static Cooldown getVariableCooldown(
			int milliseconds,
			int variance) {

		return new Cooldown(milliseconds, variance);
	}

	public static void setCurrentShipType(
			Ship.ShipType type) {

		currentShipType = type;
	}

	public static Ship.ShipType getCurrentShipType() {
		return currentShipType;
	}
}