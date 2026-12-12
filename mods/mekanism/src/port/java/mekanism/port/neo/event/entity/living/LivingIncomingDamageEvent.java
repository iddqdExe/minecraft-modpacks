package mekanism.port.neo.event.entity.living;

import mekanism.port.bus.api.ICancellableEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import mekanism.port.neo.common.damagesource.DamageContainer;
import net.minecraft.world.entity.LivingEntity;

public final class LivingIncomingDamageEvent implements ICancellableEvent {
    private final LivingEntity entity;
    private final DamageContainer container;
    private final List<BiFunction<DamageContainer, Float, Float>> armor = new ArrayList<>();
    private boolean canceled;

    public LivingIncomingDamageEvent(LivingEntity entity, DamageContainer container) {
        this.entity = entity;
        this.container = container;
    }
    public LivingEntity getEntity() { return entity; }
    public DamageContainer getContainer() { return container; }
    public void setCanceled(boolean value) { canceled = value; }
    public boolean isCanceled() { return canceled; }
    public void addReductionModifier(DamageContainer.Reduction phase, BiFunction<DamageContainer, Float, Float> modifier) {
        if (phase == DamageContainer.Reduction.ARMOR) armor.add(modifier);
    }
    public float applyArmorReduction(float amount) {
        for (var modifier : armor) amount = modifier.apply(container, amount);
        return amount;
    }

    public float afterArmor(float remaining) {
        if (armor.isEmpty()) return remaining;
        float damage = container.getNewDamage();
        float reduction = damage - remaining;
        float adjusted = applyArmorReduction(reduction);
        // Сохраняем точный результат ванили, если модуль не поглотил урон.
        return adjusted == reduction ? remaining : Math.max(0, damage - adjusted);
    }
}
