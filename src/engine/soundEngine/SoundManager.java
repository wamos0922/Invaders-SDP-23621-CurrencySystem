package engine.soundEngine;

import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Logger;

import engine.Core;
import engine.ProfileSession;
import skilltree.SaveFile;

/**
 * Central entry point for all audio in the game.
 *
 * <p>This is the only class call sites ever talk to. It owns the audio
 * backend, the volumes and the state of the background music, so playing
 * music and effects stays consistent no matter where it is triggered:</p>
 *
 * <pre>
 * SoundManager.getInstance().playSfx(Sound.SHOOT);
 * SoundManager.getInstance().playBgm(Sound.BGM_GAME);
 * </pre>
 *
 * <p>The manager is a singleton because the underlying audio lines are a
 * process wide resource. Two independent audio managers would compete for
 * the same mixer and produce crackling or dropped sounds.</p>
 *
 * @author Invaders Sound Team
 */
public final class SoundManager {

	/** Singleton instance of the class. */
	private static SoundManager instance;
	/** Application logger. */
	private static Logger logger;
	/** Default volume of sound effects. */
	private static final float DEFAULT_SFX_VOLUME = 0.7f;
	/** Default volume of background music. */
	private static final float DEFAULT_BGM_VOLUME = 0.5f;

	/** Backend that does the actual playback. */
	private final AudioBackend backend;
	/** Volume of sound effects. */
	private float sfxVolume;
	/** Volume of background music. */
	private float bgmVolume;
	/** Whether all audio is muted. */
	private boolean muted;
	/** Music that should be playing, even while muted. */
	private Sound currentBgm;
	/** Looping SFX that should resume when audio is unmuted. */
	private final Set<Sound> loopingSfx = EnumSet.noneOf(Sound.class);

	/**
	 * Private constructor.
	 */
	private SoundManager() {
		logger = Core.getLogger();
		sfxVolume = DEFAULT_SFX_VOLUME;
		bgmVolume = DEFAULT_BGM_VOLUME;

		AudioBackend chosen;
		try {
			chosen = JavaSoundBackend.isAvailable()
					? new JavaSoundBackend()
					: new SilentBackend();
		} catch (RuntimeException e) {
			logger.warning("Audio initialization failed: " + e.getMessage());
			chosen = new SilentBackend();
		}
		backend = chosen;
	}

	/**
	 * Returns the shared instance of SoundManager.
	 *
	 * @return Shared instance of SoundManager.
	 */
	public static synchronized SoundManager getInstance() {
		if (instance == null)
			instance = new SoundManager();
		return instance;
	}

	/**
	 * Loads all sound effects into memory. Call once at startup so the first
	 * shot does not stutter. Background music is streamed on demand instead,
	 * because it is much larger.
	 */
	public synchronized void preloadSfx() {
		for (Sound sound : Sound.values())
			backend.preload(sound);
	}

	/**
	 * Plays a short effect. Ignored while muted, at zero SFX volume,
	 * or when the sound is not an effect.
	 *
	 * @param sound
	 *            Effect to play.
	 */
	public synchronized void playSfx(final Sound sound) {
		if (muted || sfxVolume == 0f || sound == null)
			return;
		if (sound.getCategory() != Sound.Category.SFX)
			return;
		backend.playSfx(sound, sfxVolume);
	}

	/**
	 * Loops an effect until stopSfx is called. Active loops are remembered so
	 * they can be stopped while muted and resumed when audio is unmuted.
	 */
	public synchronized void loopSfx(final Sound sound) {
		if (sound == null || sound.getCategory() != Sound.Category.SFX)
			return;
		if (loopingSfx.contains(sound))
			return;
		loopingSfx.add(sound);
		if (!muted)
			backend.loopSfx(sound, sfxVolume);
	}

	/** Stops one effect, including while muted. Does not affect BGM. */
	public synchronized void stopSfx(final Sound sound) {
		if (sound != null && sound.getCategory() == Sound.Category.SFX) {
			loopingSfx.remove(sound);
			backend.stopSfx(sound);
		}
	}

	/**
	 * Switches the background music. Does nothing if the requested track is
	 * already playing, so screens can call this every frame safely.
	 *
	 * @param sound
	 *            Music to play.
	 */
	public synchronized void playBgm(final Sound sound) {
		if (sound == null || sound.getCategory() != Sound.Category.BGM)
			return;
		if (sound == currentBgm && backend.isBgmPlaying())
			return;

		currentBgm = sound;
		if (muted)
			return;
		backend.playBgm(sound, bgmVolume);
	}

	/**
	 * Stops the background music and forgets the current track.
	 */
	public synchronized void stopBgm() {
		currentBgm = null;
		backend.stopBgm();
	}

	/**
	 * Returns the track that should currently be playing.
	 *
	 * @return Current background music, or null if none was requested.
	 */
	public synchronized Sound getCurrentBgm() {
		return currentBgm;
	}

	/**
	 * Mutes or unmutes all audio. Music keeps its position, so unmuting
	 * resumes the current track.
	 *
	 * @param mute
	 *            True to silence everything.
	 */
	public synchronized void setMuted(final boolean mute) {
		if (muted == mute)
			return;

		muted = mute;
		if (muted) {
			backend.stopBgm();
			// Stop one-shots as well as loops; only loops may resume on unmute.
			for (Sound sound : Sound.values())
				if (sound.getCategory() == Sound.Category.SFX)
					backend.stopSfx(sound);
		} else {
			if (currentBgm != null)
				backend.playBgm(currentBgm, bgmVolume);
			for (Sound sound : loopingSfx)
				backend.loopSfx(sound, sfxVolume);
		}
	}

	/**
	 * Tells whether audio is muted.
	 *
	 * @return True when all audio is silenced.
	 */
	public synchronized boolean isMuted() {
		return muted;
	}

	/**
	 * Sets the volume of one category.
	 *
	 * @param category
	 *            Category to adjust.
	 * @param volume
	 *            Volume between 0.0 and 1.0, clamped.
	 */
	public synchronized void setVolume(final Sound.Category category,
			final float volume) {
		if (!Float.isFinite(volume)) return;
		float clamped = Math.max(0.0f, Math.min(1.0f, volume));
		if (getVolume(category) == clamped) return;
		if (category == Sound.Category.BGM) {
			bgmVolume = clamped;
			backend.setBgmVolume(muted ? 0.0f : clamped);
		} else {
			sfxVolume = clamped;
			// A short effect that is already playing must also become silent at zero.
			if (clamped == 0f)
				for (Sound sound : Sound.values())
					if (sound.getCategory() == Sound.Category.SFX && !loopingSfx.contains(sound))
						backend.stopSfx(sound);
		}
		if (ProfileSession.getActive() != null) {
			Properties values = new Properties();
			values.setProperty("bgm", Float.toString(bgmVolume));
			values.setProperty("sfx", Float.toString(sfxVolume));
			if (!SaveFile.write(SaveFile.locate("audio-settings"), values, "Profile audio settings"))
				logger.warning("Could not save profile audio settings.");
		}
	}

	/** Load after profile activation, including when audio was used by the startup menu. */
	public synchronized void loadProfileVolumes() {
		if (ProfileSession.getActive() == null) return;
		Properties values = SaveFile.read(SaveFile.locate("audio-settings"));
		bgmVolume = savedVolume(values, "bgm", DEFAULT_BGM_VOLUME);
		sfxVolume = savedVolume(values, "sfx", DEFAULT_SFX_VOLUME);
		backend.setBgmVolume(muted ? 0.0f : bgmVolume);
	}

	private static float savedVolume(Properties values, String key, float fallback) {
		try {
			float value = Float.parseFloat(values.getProperty(key, Float.toString(fallback)));
			return Float.isFinite(value) ? Math.max(0f, Math.min(1f, value)) : fallback;
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	/**
	 * Returns the volume of one category.
	 *
	 * @param category
	 *            Category to query.
	 * @return Volume between 0.0 and 1.0.
	 */
	public synchronized float getVolume(final Sound.Category category) {
		return category == Sound.Category.BGM ? bgmVolume : sfxVolume;
	}

	/**
	 * Releases all audio resources. Called when the game exits.
	 */
	public synchronized void dispose() {
		currentBgm = null;
		loopingSfx.clear();
		backend.dispose();
	}
}
