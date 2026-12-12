package mekanism.port.neo.common.damagesource;

import net.minecraft.world.damagesource.DamageSource;

public final class DamageContainer {
    public enum Reduction { ARMOR }
    private final DamageSource source;
    private float damage;
    private boolean sideEffects = true;

    public DamageContainer(DamageSource source, float damage) { this.source = source; this.damage = damage; }
    public float getNewDamage() { return damage; }
    public void setNewDamage(float damage) { this.damage = damage; }
    public DamageSource getSource() { return source; }
    public void setShouldCauseSideEffects(boolean value) { sideEffects = value; }
    public boolean shouldCauseSideEffects() { return sideEffects; }
}
