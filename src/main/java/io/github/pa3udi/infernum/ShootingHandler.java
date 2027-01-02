package io.github.pa3udi.infernum;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.Array;

public class ShootingHandler {
    private static final int NEVER = -1_000_000;

    private Player player;
    private Array<Bullet> bullets;
    private Sound shootSound;
    private Sound smgSound;
    private Sound shotgunSound;
    private OrthographicCamera camera;
    /** Hangi silahla olursa olsun son atış; silah değiştirmek beklemeyi sıfırlamaz. */
    private int lastShotTick = NEVER;
    private final Runnable timeGun;
    private float MasterSound;

    public ShootingHandler(Player player, Array<Bullet> bullets,
                           Sound shootSound, Sound smgSound, Sound shotgunSound,
                           OrthographicCamera camera, Runnable timeGun) {
        this.player       = player;
        this.bullets      = bullets;
        this.shootSound   = shootSound;
        this.smgSound     = smgSound;
        this.shotgunSound = shotgunSound;
        this.camera       = camera;
        this.timeGun      = timeGun;

        this.MasterSound  = AbstractGameScreen.getMasterSound();
    }

    public void handle(int currentTick) {
        if (player.dead) return;
        Weapons w = player.getWeapon();
        if (w == null) return;

        boolean triggerNow = player.isTriggerPressed();
        boolean shootInput;

        if (w.isAutomatic()) {
            shootInput = Gdx.input.isButtonPressed(Input.Buttons.LEFT) || triggerNow;
        } else {
            shootInput = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                    || (triggerNow && !player.prevTriggerFired);
        }

        player.prevTriggerFired = triggerNow;

        if (w.getType() == Weapons.WeaponType.TIME_GUN) {
            if (shootInput) timeGun.run(); // atış sayılmaz: hemen silah değiştirip ateş edilebilir
            return;
        }

        if (shootInput && currentTick - lastShotTick > w.getFireRateTicks()) {
            float baseAngle = player.getAngleToMouse(camera);

            Bullet.BulletType bulletType = switch (w.getType()) {
                case SHOTGUN -> {
                    SoundVariation.play(shotgunSound, 0.7f * MasterSound);
                    yield Bullet.BulletType.AMMO;
                }
                case SMG -> {
                    SoundVariation.play(smgSound, 0.7f * MasterSound);
                    yield Bullet.BulletType.AMMO_SMG;
                }
                default -> {
                    SoundVariation.play(shootSound, 0.7f * MasterSound);
                    yield Bullet.BulletType.AMMO_PISTOL;
                }
            };

            for (int i = 0; i < w.getBulletCount(); i++) {
                float spread = MathUtils.random(-w.getBulletSpread(), w.getBulletSpread());
                bullets.add(new Bullet(
                        player.getCenterX(),
                        player.getCenterY(),
                        baseAngle + spread,
                        bulletType
                ));
            }

            lastShotTick = currentTick;
        }
    }
}