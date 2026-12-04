package story;

import engine.ProfileSession;
import engine.soundEngine.AudioBackend;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.Clip;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-175: exercise the real StoryPanel with a recording audio backend. */
final class StorySfxRegressionTest {
    private static final String TYPING = "STORY_TYPING", WRENCH = "STORY_WRENCH";

    private record Playback(String sound, float volume) { }

    private static final class RecordingBackend implements AudioBackend {
        final List<Playback> played = new ArrayList<>();
        final Set<String> active = new HashSet<>();
        int bgmStops;
        public void preload(Sound sound) { }
        public void playSfx(Sound sound, float volume) {
            played.add(new Playback(sound.name(), volume));
            active.add(sound.name());
        }
        public void stopSfx(Sound sound) { active.remove(sound.name()); }
        public void playBgm(Sound sound, float volume) { }
        public void stopBgm() { bgmStops++; }
        public boolean isBgmPlaying() { return false; }
        public void setBgmVolume(float volume) { }
        public void dispose() { }
    }

    @FunctionalInterface
    private interface Scenario {
        void run(StoryPanel panel, SoundManager manager, RecordingBackend audio,
                 AtomicInteger legacyStarts) throws Exception;
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void call(StoryPanel panel, String method) throws Exception {
        Method m = StoryPanel.class.getDeclaredMethod(method);
        m.setAccessible(true);
        m.invoke(panel);
    }

    private static void withPanel(float volume, boolean muted, Scenario scenario) throws Exception {
        // Run everything in a single EDT event: the Swing timers cannot race the assertions.
        SwingUtilities.invokeAndWait(() -> {
            try {
                Field singleton = field(SoundManager.class, "instance");
                Object previous = singleton.get(null);
                Constructor<SoundManager> ctor = SoundManager.class.getDeclaredConstructor();
                ctor.setAccessible(true);
                SoundManager manager = ctor.newInstance();
                RecordingBackend audio = new RecordingBackend();
                field(SoundManager.class, "backend").set(manager, audio);
                singleton.set(null, manager);
                StoryPanel panel = null;
                try {
                    // Set initial settings in memory; no real profile is written.
                    field(SoundManager.class, "sfxVolume").setFloat(manager, volume);
                    manager.setMuted(muted);
                    panel = new StoryPanel(6, 6, () -> { }); // Panel 6 has no BGM.
                    AtomicInteger legacyStarts = new AtomicInteger();
                    // On RED, substitute the legacy typing Clip so actual starts are observable
                    // even on machines with no audio mixer. On GREEN the field is gone.
                    try {
                        Field typing = field(StoryPanel.class, "typingSound");
                        Clip original = (Clip) typing.get(panel);
                        if (original != null) original.close();
                        Clip fake = (Clip) Proxy.newProxyInstance(Clip.class.getClassLoader(),
                                new Class<?>[]{Clip.class}, (proxy, method, args) -> {
                                    if (method.getName().equals("start")) legacyStarts.incrementAndGet();
                                    return null;
                                });
                        typing.set(panel, fake);
                    } catch (NoSuchFieldException fixed) { /* shared audio backend */ }
                    scenario.run(panel, manager, audio, legacyStarts);
                } finally {
                    try { if (panel != null) panel.close(); }
                    finally { singleton.set(null, previous); }
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @ParameterizedTest
    @ValueSource(floats = {0.5f, 1.0f})
    void bothEffectsUseConfiguredSfxVolume(float volume) throws Exception {
        withPanel(volume, false, (panel, manager, audio, legacy) -> {
            int bgmStops = audio.bgmStops;
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertEquals(List.of(new Playback(TYPING, volume), new Playback(WRENCH, volume)), audio.played);
            assertEquals(0, legacy.get());
            assertEquals(bgmStops, audio.bgmStops, "SFX must not stop BGM");
        });
    }

    @Test void zeroVolumeDoesNotStartEitherEffect() throws Exception {
        withPanel(0f, false, (panel, manager, audio, legacy) -> {
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertTrue(audio.played.isEmpty());
            assertEquals(0, legacy.get(), "Legacy typing Clip bypassed zero volume");
        });
    }

    @Test void mutedDoesNotStartEitherEffect() throws Exception {
        withPanel(1f, true, (panel, manager, audio, legacy) -> {
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertTrue(audio.played.isEmpty());
            assertEquals(0, legacy.get(), "Legacy typing Clip bypassed mute");
        });
    }

    @Test void finishingDialogueStopsTypingButNotWrench() throws Exception {
        withPanel(1f, false, (panel, manager, audio, legacy) -> {
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            call(panel, "stopSound");
            assertFalse(audio.active.contains(TYPING));
            assertTrue(audio.active.contains(WRENCH));
        });
    }

    @Test void closingCutsceneStopsBothEffects() throws Exception {
        withPanel(1f, false, (panel, manager, audio, legacy) -> {
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertEquals(Set.of(TYPING, WRENCH), audio.active);
            panel.close();
            assertTrue(audio.active.isEmpty());
        });
    }

    @Test void mutingStopsActiveOneShotsAndUnmutingDoesNotReplayThem() throws Exception {
        withPanel(1f, false, (panel, manager, audio, legacy) -> {
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertEquals(Set.of(TYPING, WRENCH), audio.active);
            manager.setMuted(true);
            assertTrue(audio.active.isEmpty());
            manager.setMuted(false);
            assertEquals(2, audio.played.size());
            call(panel, "playSound");
            assertEquals(3, audio.played.size());
        });
    }

    @Test void settingSfxToZeroStopsActiveOneShots() throws Exception {
        withPanel(1f, false, (panel, manager, audio, legacy) -> {
            assertNull(ProfileSession.getActive(), "Do not modify a real profile in this test");
            call(panel, "playSound");
            call(panel, "playWrenchDrop");
            assertEquals(Set.of(TYPING, WRENCH), audio.active);
            manager.setVolume(Sound.Category.SFX, 0f);
            assertTrue(audio.active.isEmpty());
            call(panel, "playSound");
            assertEquals(2, audio.played.size());
        });
    }

    @Test void finishedPanelCannotRestartTyping() throws Exception {
        withPanel(1f, false, (panel, manager, audio, legacy) -> {
            field(StoryPanel.class, "finished").setBoolean(panel, true);
            call(panel, "playSound");
            assertTrue(audio.played.isEmpty());
            assertEquals(0, legacy.get());
        });
    }

    @Test void panelNoLongerOwnsDirectAudioClips() {
        for (Field field : StoryPanel.class.getDeclaredFields()) {
            assertFalse(Clip.class.isAssignableFrom(field.getType()),
                    "Direct Clip bypasses shared settings: " + field.getName());
        }
    }
}
