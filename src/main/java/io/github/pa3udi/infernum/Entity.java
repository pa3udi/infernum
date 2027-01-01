package io.github.pa3udi.infernum;
public interface Entity {
    void update(float dt, float px, float py);
    float getX();
    float getY();
    boolean isDead();
    void setDead(boolean dead);
    int getHp();
    void setHp(int hp);
    int getMaxHp();
    /** Bıçağın verdiği hasar; çoğu düşman tek vuruşta ölür. */
    default int getBayonetDamage() { return getHp(); }
    com.badlogic.gdx.graphics.Texture getTexture();
}