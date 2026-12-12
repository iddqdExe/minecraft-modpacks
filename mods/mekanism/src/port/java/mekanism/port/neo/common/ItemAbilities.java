package mekanism.port.neo.common;

import java.util.Set;
import net.minecraft.world.item.ItemInstance;

public final class ItemAbilities {
    private ItemAbilities() {}

    public interface Provider {
        boolean canPerformAction(ItemInstance instance, ItemAbility action);
    }

    public static boolean canPerformAction(ItemInstance stack, ItemAbility action) {
        return stack.typeHolder().value() instanceof Provider item && item.canPerformAction(stack, action);
    }

    public static final ItemAbility AXE_DIG = ItemAbility.get("axe_dig");
    public static final ItemAbility HOE_DIG = ItemAbility.get("hoe_dig");
    public static final ItemAbility SHOVEL_DIG = ItemAbility.get("shovel_dig");
    public static final ItemAbility SHOVEL_DOUSE = ItemAbility.get("shovel_douse");
    public static final ItemAbility PICKAXE_DIG = ItemAbility.get("pickaxe_dig");
    public static final ItemAbility SWORD_DIG = ItemAbility.get("sword_dig");
    public static final ItemAbility FIRESTARTER_LIGHT = ItemAbility.get("firestarter_light");
    public static final ItemAbility SHEARS_DIG = ItemAbility.get("shears_dig");
    public static final ItemAbility SHEARS_DISARM = ItemAbility.get("shears_disarm");
    public static final ItemAbility SHEARS_TRIM = ItemAbility.get("shears_trim");
    public static final Set<ItemAbility> DEFAULT_SHEARS_ACTIONS = Set.of(SHEARS_DIG, SHEARS_DISARM, SHEARS_TRIM);
}
