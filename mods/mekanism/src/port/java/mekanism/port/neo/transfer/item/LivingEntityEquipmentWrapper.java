package mekanism.port.neo.transfer.item;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Доступ к надетым предметам в пределах одной операции. Примерка изменений и откат не
 *  затрагивают атрибуты сущности: меняем экипировку только при коммите внешней транзакции. */
public final class LivingEntityEquipmentWrapper extends ItemStacksResourceHandler {
    private final LivingEntity entity;
    private final List<EquipmentSlot> slots;

    private LivingEntityEquipmentWrapper(LivingEntity entity, List<EquipmentSlot> slots) {
        super(slots.size());
        this.entity = entity;
        this.slots = slots;
        for (int i = 0; i < slots.size(); i++) stacks.set(i, entity.getItemBySlot(slots.get(i)).copy());
    }

    public static LivingEntityEquipmentWrapper of(LivingEntity entity, EquipmentSlot slot) {
        return new LivingEntityEquipmentWrapper(entity, List.of(slot));
    }

    public static LivingEntityEquipmentWrapper of(LivingEntity entity, EquipmentSlot.Type type) {
        return new LivingEntityEquipmentWrapper(entity, EquipmentSlot.VALUES.stream().filter(slot -> slot.getType() == type).toList());
    }

    @Override public boolean isValid(int index, ItemResource item) {
        var slot = slots.get(index);
        return !slot.isArmor() || entity.getEquipmentSlotForItem(item.toStack(1)) == slot;
    }

    @Override protected int getCapacity(int index, ItemResource item) {
        return slots.get(index).isArmor() ? 1 : super.getCapacity(index, item);
    }

    @Override protected void onContentsChanged(int index, ItemStack previous) {
        var stack = stacks.get(index);
        if (!ItemStack.matches(stack, previous)) entity.setItemSlot(slots.get(index), stack.copy());
    }
}
