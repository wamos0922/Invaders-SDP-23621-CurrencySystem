package engine.soundEngine;

/**
 * Logical sound identifiers mapped to their audio files.
 *
 * <p>Call sites reference these constants only, never file names. That keeps
 * the engine branch independent from the branches that add the actual audio
 * files: as long as a constant and its file name match, both teams can work
 * in parallel without touching each other's lines.</p>
 *
 * <p>Files are resolved from the classpath under the project's {@code res/}
 * resource root. Audio files are uncompressed {@code .wav} (PCM), because
 * the Java Sound API cannot play {@code .mp3} or {@code .ogg} out of the box.</p>
 *
 * @author Invaders Sound Team
 */
public enum Sound {

	/** Player bullet fired. */
	SHOOT("sounds/shoot.wav", Category.SFX),
	/** Enemy ship destroyed. */
	ENEMY_EXPLOSION("sounds/enemy_explosion.wav", Category.SFX),
    /** Enemy ship hit (has HP > 1). */
    ENEMY_HIT("sounds/enemy_hit.wav", Category.SFX),
    /** Player ship damaged. */
    PLAYER_DAMAGE("sounds/player_damage.wav", Category.SFX),
    /** Player ship destroyed (game over). */
	PLAYER_EXPLOSION("sounds/player_death.wav", Category.SFX),
    /** Player ship damaged. */
	COIN_PICKUP("sounds/coin_pickup.wav", Category.SFX),
	/** Diamond picked up. */
	DIAMOND_PICKUP("sounds/diamond_pickup.wav", Category.SFX),
	/** Special item: shield collected or activated. */
	ITEM_SHIELD("sounds/item_shield.wav", Category.SFX),
	/** Special item: freeze collected or activated. */
	ITEM_FREEZE("sounds/item_freeze.wav", Category.SFX),
	/** Special item: boost collected or activated. */
	ITEM_BOOST("sounds/item_boost.wav", Category.SFX),
	/** Special item: score boost collected or activated. */
	ITEM_SCORE_BOOST("sounds/item_score_boost.wav", Category.SFX),
	/** Special item: extra life collected. */
	ITEM_LIFE("sounds/item_life.wav", Category.SFX),
	/** Special item: rapid fire collected. */
	ITEM_RAPID_FIRE("sounds/item_rapid_fire.wav", Category.SFX),
	/** Special item: bullet speed collected. */
	ITEM_BULLET_SPEED("sounds/item_bullet_speed.wav", Category.SFX),
	/** Item bought in the shop. */
	PURCHASE("sounds/purchase.wav", Category.SFX),
	/** Cursor moved to another menu entry. */
	MENU_MOVE("sounds/menu_move.wav", Category.SFX),
	/** Menu entry confirmed. */
	MENU_SELECT("sounds/menu_select.wav", Category.SFX),
	/** Menu entry cancelled or denied. */
	MENU_CANCEL("sounds/menu_cancel.wav", Category.SFX),
	/** New level started. */
	LEVEL_UP("sounds/level_up.wav", Category.SFX),
	/** Achievement unlocked. */
	ACHIEVEMENT("sounds/achievement.wav", Category.SFX),
	/** Run ended without lives left. */
	GAME_OVER("sounds/game_over.wav", Category.SFX),
	/** Level cleared with lives left. */
	VICTORY("sounds/victory.wav", Category.SFX),
	/** Story tutorial intro: the stolen ship powering up (GOG-31). */
	SHIP_POWER_UP("sounds/ship_power_up.wav", Category.SFX),
	/** Story tutorial: jet thrusters as the ship launches (GOG-31). */
	SHIP_LAUNCH("sounds/ship_launch.wav", Category.SFX),
	/** Incoming Story boss alarm (GOG-101). */
	BOSS_WARNING("sounds/alarm.wav", Category.SFX),
	/** Boss HUD phase change and repair cues (GOG-98). */
	BOSS_PHASE_CHANGE("sounds/boss_phase_change.wav", Category.SFX),
	BOSS_HEAL("sounds/boss_heal.wav", Category.SFX),
	/** Story dialogue typing and panel 6 wrench drop (GOG-175). */
	STORY_TYPING("sounds/Typing_Sound.wav", Category.SFX),
	STORY_WRENCH("sounds/wrench.wav", Category.SFX),

    /** Endless power-up selection card spinning loop. */
    CARD_SELECTION_SPIN("sounds/card-selection/card_spin.wav", Category.SFX),
    /** Sound played when the spinning card separates into three choices. */
    CARD_SELECTION_REVEAL("sounds/card-selection/card_reveal.wav", Category.SFX),
    /** Endless power-up selection carousel movement. */
    CARD_SELECTION_SLIDE("sounds/card-selection/card_slide.wav", Category.SFX),
    /** Endless power-up selection confirmation. */
    CARD_SELECTION_CONFIRM("sounds/card-selection/card_confirm.wav", Category.SFX),


	/** Chain Lightning hop sound variants, allowing rapid hops to overlap. */
	CHAIN_LIGHTNING_LINK_1("sounds/endless_cards/offensive/chain_lightning/link_1.wav", Category.SFX),
	CHAIN_LIGHTNING_LINK_2("sounds/endless_cards/offensive/chain_lightning/link_2.wav", Category.SFX),
	CHAIN_LIGHTNING_LINK_3("sounds/endless_cards/offensive/chain_lightning/link_3.wav", Category.SFX),
	CHAIN_LIGHTNING_LINK_4("sounds/endless_cards/offensive/chain_lightning/link_4.wav", Category.SFX),
	/** Explosive RPG volley launch. */
	EXPLOSIVE_RPG_LAUNCH("sounds/endless_cards/offensive/explosive_rpg/launch.wav", Category.SFX),
	/** Explosive RPG target acquisition and reacquisition. */
	EXPLOSIVE_RPG_TARGET_LOCK("sounds/endless_cards/offensive/explosive_rpg/target_lock.wav", Category.SFX),
	/** Explosive RPG impact blast. */
	EXPLOSIVE_RPG_EXPLOSION("sounds/endless_cards/offensive/explosive_rpg/explosion.wav", Category.SFX),
	/** Piercing Bullet card projectile passing through an enemy. */
	PIERCING_BULLET_HIT("sounds/endless_cards/offensive/piercing_bullet/pierce.wav", Category.SFX),

	/** Deflect Barrier activation after the player takes a hit. */
	DEFLECT_BARRIER_ACTIVATE("sounds/endless_cards/defensive/deflect_barrier/activate.wav", Category.SFX),
	/** Sound played whenever Deflect Barrier reflects an enemy projectile. */
	DEFLECT_BARRIER_HIT("sounds/endless_cards/defensive/deflect_barrier/deflect.wav", Category.SFX),
	/** Emergency Barrier activation after the player takes a hit. */
	EMERGENCY_BARRIER_ACTIVATE("sounds/endless_cards/defensive/emergency_barrier/activate.wav", Category.SFX),
	/** Freeze Enemy activation cue at the beginning of a level. */
	FREEZE_ENEMY_ACTIVATE("sounds/endless_cards/defensive/freeze_enemy/activate.wav", Category.SFX),
	/** Continuous icy ambience while Freeze Enemy is active. */
	FREEZE_ENEMY_AMBIENCE("sounds/endless_cards/defensive/freeze_enemy/ambience.wav", Category.SFX),
	/** Energy Shield activation at the beginning of a level. */
	ENERGY_SHIELD_ACTIVATE("sounds/endless_cards/defensive/energy_shield/activate.wav", Category.SFX),
	/** Energy Shield breaking after its final charge is consumed. */
	ENERGY_SHIELD_BREAK("sounds/endless_cards/defensive/energy_shield/break.wav", Category.SFX),

	/** Background music of the title screen. */
	BGM_TITLE("sounds/bgm_title.wav", Category.BGM),
	/** Background music played during a run. */
	BGM_GAME("sounds/bgm_game.wav", Category.BGM),
    /** Tense looping music while choosing an Endless power-up card. */
    BGM_CARD_SELECTION("sounds/card-selection/card_selection_bgm.wav", Category.BGM),
	/** Background music of the shop and other menus. */
	BGM_MENU("sounds/bgm_menu.wav", Category.BGM);

	/**
	 * Sound categories, used to apply separate volumes.
	 */
	public enum Category {
		/** Short, fire and forget effect. */
		SFX,
		/** Long, looping background music. */
		BGM
	}

	/** Classpath path of the audio file. */
	private final String path;
	/** Category the sound belongs to. */
	private final Category category;

	/**
	 * Constructor.
	 *
	 * @param path
	 *            Classpath path of the audio file.
	 * @param category
	 *            Category the sound belongs to.
	 */
	Sound(final String path, final Category category) {
		this.path = path;
		this.category = category;
	}

	/**
	 * Returns the classpath path of the audio file.
	 *
	 * @return Classpath path, relative to the resource root.
	 */
	public String getPath() {
		return path;
	}

	/**
	 * Returns the category the sound belongs to.
	 *
	 * @return Sound category.
	 */
	public Category getCategory() {
		return category;
	}
}
