package io.github.pa3udi.infernum;

import com.badlogic.gdx.audio.Sound;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * Aynı ses dosyası arka arkaya birebir aynı çalınca oluşan yapay "makineli tüfek etkisini" önler:
 * her çalışta pitch ve ses seviyesi biraz değişir, art arda iki çalışın pitch'i hep belirgin farklıdır.
 */
public final class SoundVariation {
    static final float MIN_PITCH = 0.92f;
    static final float MAX_PITCH = 1.08f;
    /** Aynı sesin art arda iki çalışı arasındaki en küçük pitch farkı. */
    static final float MIN_PITCH_STEP = 0.03f;
    /** Ses seviyesi sadece kısılır; OpenAL 1'in üstünü zaten kırpar. */
    static final float MIN_VOLUME_SCALE = 0.88f;

    // Oynanışın rastgele sayı dizisini etkilememesi için ayrı üreteç.
    private static final Random rnd = new Random();
    private static final Map<Sound, Float> lastPitches = new WeakHashMap<>();

    private SoundVariation() {}

    public static long play(Sound sound, float volume) {
        Float last = lastPitches.get(sound);
        float pitch;
        do {
            pitch = between(MIN_PITCH, MAX_PITCH);
        } while (last != null && Math.abs(pitch - last) < MIN_PITCH_STEP);
        lastPitches.put(sound, pitch);
        return sound.play(volume * between(MIN_VOLUME_SCALE, 1f), pitch, 0f);
    }

    private static float between(float min, float max) {
        return min + rnd.nextFloat() * (max - min);
    }
}
