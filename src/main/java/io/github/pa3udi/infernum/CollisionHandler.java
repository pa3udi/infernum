package io.github.pa3udi.infernum;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.audio.Sound;

public class CollisionHandler {
    private EntityManager entityManager;
    private Array<Bullet> bullets;
    private Array<BloodParticle> bloods;
    private Player player;
    private Sound popSound;
    private Sound tinSound;
    private Sound splatSound;
    private CollisionListener listener;
    private DamageFlashManager damageFlashManager;
    private boolean damageCalledThisFrame = false;

    private float MasterSound;

    public static boolean godMode = false;


    public interface CollisionListener {
        void onEnemyKilled(Entity e);
        void onPlayerDamaged();
        void onPlayerSlowed(BloodParticle b);
    }

    public CollisionHandler(EntityManager entityManager, Array<Bullet> bullets,
                            Array<BloodParticle> bloods, Player player,
                            Sound popSound, Sound tinSound, Sound splatSound,
                            DamageFlashManager damageFlashManager,
                            CollisionListener listener) {
        this.entityManager = entityManager;
        this.bullets       = bullets;
        this.bloods        = bloods;
        this.player        = player;
        this.popSound      = popSound;
        this.tinSound      = tinSound;
        this.splatSound    = splatSound;
        this.damageFlashManager = damageFlashManager;
        this.listener      = listener;


        this.MasterSound   = AbstractGameScreen.getMasterSound();
    }


    public void handleAll(boolean hitCooldownRunning, int currentTick) {
        damageCalledThisFrame = false;
        handleBulletEnemy(currentTick);
        handlePlayerEnemy(hitCooldownRunning, currentTick);
        handlePlayerBlood(hitCooldownRunning);
    }
    private void handleBulletEnemy(int currentTick) {
        for (Entity e : entityManager.getAll()) {
            for (Bullet b : bullets) {
                if (b.dead) continue;
                if (!e.isDead() && checkBulletCollision(e.getX(), e.getY(), b.x, b.y)) {
                    int damage = resolveDamage(e, b);
                    e.setHp(e.getHp() - damage);
                    damageFlashManager.triggerEnemyFlash(e, currentTick);
                    if (e.getHp() <= 0) {
                        e.setDead(true);
                        listener.onEnemyKilled(e);
                    }
                }
            }
        }
    }

    private void handlePlayerEnemy(boolean hitCooldownRunning, int currentTick) {
        if (player.dead || hitCooldownRunning || damageCalledThisFrame || godMode) return;
        for (Entity e : entityManager.getAll()) {
            if (!e.isDead() && checkPlayerCollision(e.getX(), e.getY())) {
                damageCalledThisFrame = true;
                damageFlashManager.triggerPlayerFlash(currentTick);
                listener.onPlayerDamaged();
                return;
            }
        }
    }

    private void handlePlayerBlood(boolean hitCooldownRunning) {
        if (player.dead || hitCooldownRunning) return;
        for (BloodParticle b : bloods) {
            if (b.dead) continue;
            float dist = Vector2.dst(b.x + 4, b.y + 4, player.getCenterX(), player.getCenterY());
            if (dist < 36f) {
                b.dead = true;
                listener.onPlayerSlowed(b);
            }
        }
    }

    private boolean checkBulletCollision(float ex, float ey, float bx, float by) {
        float dist = Vector2.dst(ex + 32, ey + 32, bx + 4, by + 4);
        return dist < 36f;
    }

    private boolean checkPlayerCollision(float ex, float ey) {
        float dist = Vector2.dst(ex + 32, ey + 32, player.getCenterX(), player.getCenterY());
        return dist < 64f;
    }

    private int resolveDamage(Entity e, Bullet b) {
        if (e instanceof Enemy) {
            switch (b.getBulletType()) {
                case AMMO_SMG:    SoundVariation.play(splatSound, 1 * MasterSound); return 15;
                case AMMO_PISTOL: SoundVariation.play(tinSound, 1f * MasterSound); b.dead = true; return 3;
                case AMMO:        SoundVariation.play(tinSound, 1f * MasterSound); b.dead = true; return 2;
            }
        } else if (e instanceof Enemy2) {
            switch (b.getBulletType()) {
                case AMMO:        SoundVariation.play(splatSound, 1 * MasterSound); return 30;
                case AMMO_SMG:    SoundVariation.play(tinSound, 1f * MasterSound); SoundVariation.play(popSound, 0.2f * MasterSound); b.dead = true; return 5;
                case AMMO_PISTOL: SoundVariation.play(tinSound, 1f * MasterSound); SoundVariation.play(popSound, 0.2f * MasterSound); b.dead = true; return 9;
            }
        } else if (e instanceof Enemy3) {
            switch (b.getBulletType()) {
                case AMMO_PISTOL: SoundVariation.play(splatSound, 1 * MasterSound); return 8;
                case AMMO_SMG:    SoundVariation.play(tinSound, 1f * MasterSound); b.dead = true; return 2;
                case AMMO:        SoundVariation.play(tinSound, 1f * MasterSound); b.dead = true; return 1;
            }
        } else if (e instanceof Enemy4) {
            SoundVariation.play(splatSound, 1 * MasterSound);
            b.dead = true;
            return switch (b.getBulletType()) {
                case AMMO_SMG    -> 4;
                case AMMO_PISTOL -> 6;
                case AMMO        -> 4; // 6 saçmanın hepsi değse de (24) ölmez
            };
        } else if (e instanceof Enemy5) {
            SoundVariation.play(splatSound, 1 * MasterSound);
            return e.getHp(); // zayıf olduğu silahlardaki gibi mermi delip geçer
        }
        return 1;
    }
}