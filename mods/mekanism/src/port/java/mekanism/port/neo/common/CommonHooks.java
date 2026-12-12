package mekanism.port.neo.common;

import mekanism.port.neo.common.damagesource.DamageContainer;
import mekanism.port.neo.event.entity.living.LivingShieldBlockEvent;
import mekanism.port.neo.event.level.block.BreakBlockEvent;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

public final class CommonHooks {
    private static final ThreadLocal<Player> CRAFTING = new ThreadLocal<>();

    private CommonHooks() {}

    public static void init() {
        // Один и тот же обработчик безопасности для игрока и автоматов Mekanism.
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, pos, state, player)).isCanceled());
    }

    public static BreakBlockEvent fireBlockBreak(Level level, @Nullable GameType gameType, Player player, BlockPos pos, BlockState state) {
        var result = new BreakBlockEvent(level, pos, state, player);
        if (level.isClientSide()) return NeoForge.EVENT_BUS.post(result);
        result.setCanceled(!level.mayInteract(player, pos) || player.blockActionRestricted(level, pos, gameType == null ? GameType.SURVIVAL : gameType)
                || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos)));
        return result;
    }

    public static @Nullable BlockState getToolModifiedState(BlockState state, ItemAbility ability) {
        if (ability == ItemAbilities.FIRESTARTER_LIGHT &&
                (CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state))) {
            return state.setValue(BlockStateProperties.LIT, true);
        }
        if (ability == ItemAbilities.SHEARS_TRIM && state.getBlock() instanceof GrowingPlantHeadBlock plant && !plant.isMaxAge(state)) {
            return plant.getMaxAgeState(state);
        }
        return null;
    }

    public static LivingShieldBlockEvent onDamageBlock(LivingEntity entity, DamageContainer container, float damage, boolean blocked) {
        return NeoForge.EVENT_BUS.post(new LivingShieldBlockEvent(entity, container, damage, blocked));
    }

    public static @Nullable Player getCraftingPlayer() { return CRAFTING.get(); }

    public static void setCraftingPlayer(@Nullable Player player) {
        if (player == null) CRAFTING.remove();
        else CRAFTING.set(player);
    }
}
