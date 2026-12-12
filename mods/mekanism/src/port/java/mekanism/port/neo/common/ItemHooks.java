package mekanism.port.neo.common;

import java.util.function.Supplier;
import mekanism.port.neo.server.ServerLifecycleHooks;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;

/** Точечные дополнения к FabricItem. Подписываются только предметы, которым нужен соответствующий хук. */
public final class ItemHooks {
    private static Supplier<@Nullable RegistryAccess> clientRegistries = () -> null;

    private ItemHooks() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isSpectator() && stack.getItem() instanceof FirstUse item) {
                return item.onItemUseFirst(stack, new UseOnContext(player, hand, hit));
            }
            return InteractionResult.PASS;
        });
    }

    public static void clientRegistries(Supplier<@Nullable RegistryAccess> lookup) {
        clientRegistries = lookup;
    }

    public static Object enchantments(ItemStack stack, Object original, @Nullable RegistryAccess access) {
        if (stack.getItem() instanceof Enchantments item) {
            if (access == null) {
                var server = ServerLifecycleHooks.getCurrentServer();
                access = server != null && server.isSameThread() ? server.registryAccess() : clientRegistries.get();
            }
            if (access != null) {
                return item.getAllEnchantments(stack, access.lookupOrThrow(Registries.ENCHANTMENT));
            }
        }
        return original;
    }

    public static boolean bypassUse(Player player, BlockPos pos) {
        return bypassUse(player.getMainHandItem(), player.level(), pos, player)
                && bypassUse(player.getOffhandItem(), player.level(), pos, player);
    }

    private static boolean bypassUse(ItemStack stack, Level level, BlockPos pos, Player player) {
        return stack.isEmpty() || stack.getItem() instanceof SneakBypass item && item.doesSneakBypassUse(stack, level, pos, player);
    }

    public interface Enchantments {
        default int getEnchantmentLevel(ItemInstance instance, Holder<Enchantment> enchantment) {
            return instance.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment);
        }

        default ItemEnchantments getAllEnchantments(ItemStack stack, RegistryLookup<Enchantment> lookup) {
            return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        }
    }

    public interface PickProtection {
        default boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) {
            return stack.isEnchanted();
        }
    }

    public interface Destroyed {
        void onDestroyed(ItemEntity item, DamageSource source);
    }

    public interface FirstUse {
        InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context);
    }

    public interface SneakBypass {
        boolean doesSneakBypassUse(ItemStack stack, LevelReader world, BlockPos pos, Player player);
    }

    public interface Barter {
        boolean isPiglinCurrency(ItemStack stack);
    }

    public interface Snow {
        boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer);
    }

    public interface Glide {
        void onGlideDamage(ItemStack stack, LivingEntity wearer, EquipmentSlot slot);
    }

    public interface ClientTick {
        void clientInventoryTick(ItemStack stack, Level level, Entity entity, @Nullable EquipmentSlot slot);
    }
}
