package endless;

import java.io.File;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import engine.soundEngine.Sound;

/** Checks that the GOG-122 defensive-card WAV assets exist and are readable. */
public final class DefensiveCardAudioResourcesTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(final String[] args) throws Exception {
        Sound[] sounds = {
            Sound.DEFLECT_BARRIER_ACTIVATE,
            Sound.DEFLECT_BARRIER_HIT,
            Sound.EMERGENCY_BARRIER_ACTIVATE,
            Sound.FREEZE_ENEMY_ACTIVATE,
            Sound.FREEZE_ENEMY_AMBIENCE,
            Sound.ENERGY_SHIELD_ACTIVATE,
            Sound.ENERGY_SHIELD_BREAK
        };

        for (Sound sound : sounds) {
            File file = new File("res", sound.getPath());
            check(sound.getCategory() == Sound.Category.SFX,
                    sound.name() + " is registered as a sound effect");
            check(file.isFile() && file.length() > 44,
                    sound.name() + " has a non-empty WAV asset at " + file);
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(file)) {
                AudioFormat format = audio.getFormat();
                check(format.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED),
                        sound.name() + " uses PCM signed audio");
                check(format.getSampleSizeInBits() == 16 && format.getChannels() == 1,
                        sound.name() + " uses 16-bit mono audio");
                check(format.getSampleRate() == 44100.0f,
                        sound.name() + " uses the expected 44.1 kHz sample rate");
                check(audio.getFrameLength() > 0,
                        sound.name() + " contains audio frames");
            }
        }
        System.out.println("DefensiveCardAudioResourcesTest: " + checks + " checks passed");
    }
}
