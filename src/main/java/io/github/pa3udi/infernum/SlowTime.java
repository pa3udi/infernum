package io.github.pa3udi.infernum;

/**
 * 4. silahın etkisi: düşmanlar, mermiler, dalgalar ve bölüm süresi yavaşlar; oyuncu
 * ve silahlarının bekleme süresi normal hızda kalır.
 */
class SlowTime {
    /** Dünya bu kadar kat yavaşlar. */
    static final int FACTOR = 5;
    static final int DURATION_TICKS = GameTickManager.toTicks(10f);
    /** Etki bittikten sonra yeniden kullanılabilmesi için gereken süre. */
    static final int COOLDOWN_TICKS = GameTickManager.toTicks(30f);

    private static final int NEVER = -1_000_000;
    private int startTick = NEVER;

    /** Hazırsa başlatır; etki sürerken ya da dolarken bir şey yapmaz. */
    boolean start(int currentTick) {
        if (!isReady(currentTick)) return false;
        startTick = currentTick;
        return true;
    }

    boolean isActive(int currentTick) {
        return currentTick - startTick < DURATION_TICKS;
    }

    boolean isReady(int currentTick) {
        return getTicksUntilReady(currentTick) <= 0;
    }

    /** Etki sürerken 1'den 0'a iner, sonra dolarken 0'dan 1'e çıkar. */
    float getCharge(int currentTick) {
        if (isReady(currentTick)) return 1f;
        if (isActive(currentTick)) return (float) getActiveTicksLeft(currentTick) / DURATION_TICKS;
        return 1f - (float) getTicksUntilReady(currentTick) / COOLDOWN_TICKS;
    }

    /** Etki sürüyorsa bitmesine, doluyorsa hazır olmasına kalan saniye. */
    float getRemainingSeconds(int currentTick) {
        int ticks = isActive(currentTick) ? getActiveTicksLeft(currentTick) : getTicksUntilReady(currentTick);
        return Math.max(0, ticks) / 20f;
    }

    private int getActiveTicksLeft(int currentTick) {
        return startTick + DURATION_TICKS - currentTick;
    }

    private int getTicksUntilReady(int currentTick) {
        return startTick + DURATION_TICKS + COOLDOWN_TICKS - currentTick;
    }
}
