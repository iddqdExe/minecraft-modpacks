package mekanism.port.neo.transfer.fluid;

import mekanism.port.neo.capabilities.Capabilities;
import mekanism.port.neo.common.SoundActions;
import mekanism.port.neo.fluids.FluidStack;
import mekanism.port.neo.fluids.FluidType;
import mekanism.port.neo.fluids.StatefulBucketPickup;
import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.ResourceHandlerUtil;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.transaction.RootCommitJournal;
import mekanism.port.neo.transfer.transaction.Transaction;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import org.jspecify.annotations.Nullable;

/** Обмен жидкостями в мВ. Ванильные побочные эффекты ожидают подтверждения транзакции. */
public final class FluidUtil {
    private FluidUtil() {}

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, @Nullable BlockPos pos,
                                                  ResourceHandler<FluidResource> handler, @Nullable TransactionContext context) {
        var item = ItemAccess.forPlayerInteraction(player, hand).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (item == null) return false;
        try (var tx = Transaction.open(context)) {
            var moved = ResourceHandlerUtil.moveFirst(item, handler, fluid -> true, Integer.MAX_VALUE, tx);
            boolean filled = moved == null;
            if (filled) moved = ResourceHandlerUtil.moveFirst(handler, item, fluid -> true, Integer.MAX_VALUE, tx);
            if (moved == null) return false;
            var at = pos == null ? player.blockPosition() : pos.immutable();
            var level = player.level();
            var action = filled ? SoundActions.BUCKET_FILL : SoundActions.BUCKET_EMPTY;
            var sound = moved.resource().getFluidType().getSound(player, level, at, action);
            new RootCommitJournal(() -> level.playSound(null, at, sound, SoundSource.BLOCKS, 1, 1)).updateSnapshots(tx);
            tx.commit();
            return true;
        }
    }

    public static FluidStack tryPickupFluid(ResourceHandler<FluidResource> handler, @Nullable Player player, Level level,
                                            BlockPos pos, TransactionContext context) {
        BlockPos at = pos.immutable();
        var state = level.getBlockState(at);
        var source = state.getFluidState();
        if (!source.isSource() || !(state.getBlock() instanceof BucketPickup pickup)) return FluidStack.EMPTY;
        var resource = FluidResource.of(source.getType());
        if (resource.isEmpty()) return FluidStack.EMPTY;
        try (var tx = Transaction.open(context)) {
            if (handler.insert(resource, FluidType.BUCKET_VOLUME, tx) != FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
            new RootCommitJournal(() -> {
                if (!pickup.pickupBlock(player, level, at, state).isEmpty()) {
                    var pickupSound = pickup instanceof StatefulBucketPickup block ? block.getPickupSound(state) : pickup.getPickupSound();
                    pickupSound.ifPresent(sound -> level.playSound(null, at, sound, SoundSource.BLOCKS, 1, 1));
                }
            }).updateSnapshots(tx);
            tx.commit();
            return resource.toStack(FluidType.BUCKET_VOLUME);
        }
    }

    public static FluidStack tryPlaceFluid(ResourceHandler<FluidResource> handler, @Nullable Player player, Level level,
                                           BlockPos pos, boolean skipSource, TransactionContext context) {
        BlockPos at = pos.immutable();
        for (int index = 0; index < handler.size(); index++) {
            var resource = handler.getResource(index);
            if (!canPlace(resource, player, level, at, skipSource)) continue;
            try (var tx = Transaction.open(context)) {
                if (handler.extract(resource, FluidType.BUCKET_VOLUME, tx) != FluidType.BUCKET_VOLUME) continue;
                new RootCommitJournal(() -> place(resource, player, level, at)).updateSnapshots(tx);
                tx.commit();
                return resource.toStack(FluidType.BUCKET_VOLUME);
            }
        }
        return FluidStack.EMPTY;
    }

    public static boolean tryPlaceFluid(FluidResource resource, @Nullable Player player, Level level,
                                        BlockPos pos, boolean skipSource) {
        return canPlace(resource, player, level, pos, skipSource) && place(resource, player, level, pos);
    }

    private static boolean canPlace(FluidResource resource, @Nullable Player player, Level level,
                                    BlockPos at, boolean skipSource) {
        if (resource.isEmpty() || !resource.isComponentsPatchEmpty() || level.isOutsideBuildHeight(at)) return false;
        var fluid = resource.getFluid();
        if (!(fluid.getBucket() instanceof BucketItem bucket) || bucket.getContent() != fluid ||
                !resource.getFluidType().canBePlacedInLevel(level, at, resource.toStack(FluidType.BUCKET_VOLUME))) return false;
        var state = level.getBlockState(at);
        if (skipSource && state.getFluidState().isSource()) return false;
        return state.isAir() || state.canBeReplaced(fluid) ||
                state.getBlock() instanceof LiquidBlockContainer container && container.canPlaceLiquid(player, level, at, state, fluid);
    }

    private static boolean place(FluidResource resource, @Nullable Player player, Level level, BlockPos at) {
        return ((BucketItem) resource.getFluid().getBucket()).emptyContents(player, level, at, null);
    }
}
