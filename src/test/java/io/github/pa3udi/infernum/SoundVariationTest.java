package io.github.pa3udi.infernum;

import com.badlogic.gdx.audio.Sound;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundVariationTest {

    @Test
    void repeatedSoundsVaryWithinLimits() {
        List<float[]> plays = new ArrayList<>();
        Sound sound = (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(), new Class<?>[]{Sound.class},
                (p, m, a) -> switch (m.getName()) {
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> {
                        plays.add(new float[]{(Float) a[0], (Float) a[1], (Float) a[2]});
                        yield 0L;
                    }
                });

        for (int i = 0; i < 1000; i++) SoundVariation.play(sound, 0.7f);

        assertEquals(1000, plays.size());
        for (int i = 0; i < plays.size(); i++) {
            float volume = plays.get(i)[0], pitch = plays.get(i)[1];
            assertTrue(volume >= 0.7f * SoundVariation.MIN_VOLUME_SCALE - 1e-5f && volume <= 0.7f + 1e-5f);
            assertTrue(pitch >= SoundVariation.MIN_PITCH && pitch <= SoundVariation.MAX_PITCH);
            assertEquals(0f, plays.get(i)[2]);
            if (i > 0) assertTrue(Math.abs(pitch - plays.get(i - 1)[1]) >= SoundVariation.MIN_PITCH_STEP);
        }
    }
}
