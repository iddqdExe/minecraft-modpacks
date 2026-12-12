package mekanism.port.neo.transfer.fluid;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import mekanism.port.neo.fluids.StatefulBucketPickup;
import mekanism.port.neo.transfer.transaction.SnapshotJournal;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** Одна позиция остаётся занятой до отката или подтверждения корневой транзакции. */
final class PickupJournal extends SnapshotJournal<BlockState> {
    private record Source(Level level, BlockPos pos) {}
    private static final Set<Source> BUSY = ConcurrentHashMap.newKeySet();

    private final Source source;
    private final BucketPickup pickup;
    private BlockState drained;

    private PickupJournal(Source source, BucketPickup pickup) {
        this.source = source;
        this.pickup = pickup;
    }

    static boolean take(Level level, BlockPos pos, BlockState state, BucketPickup pickup, @Nullable Player player, TransactionContext tx) {
        // Произвольный BucketPickup может уничтожить блок с инвентарём. Поддерживаем только
        // источники и осушение на месте, для которых достаточно восстановить BlockState.
        if (pickup.getClass() != LiquidBlock.class && !(pickup instanceof StatefulBucketPickup)
                && !(pickup instanceof SimpleWaterloggedBlock && state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.setValue(BlockStateProperties.WATERLOGGED, false).canSurvive(level, pos))) return false;
        var source = new Source(level, pos);
        if (level.getBlockState(pos) != state || !BUSY.add(source)) return false;
        var journal = new PickupJournal(source, pickup);
        journal.updateSnapshots(tx);
        try {
            var result = pickup.pickupBlock(player, level, pos, state);
            return !result.isEmpty() && result.getItem() instanceof BucketItem bucket
                    && bucket.getContent() == state.getFluidState().getType() && level.getFluidState(pos).isEmpty();
        } finally {
            journal.drained = level.getBlockState(pos);
        }
    }

    @Override protected BlockState createSnapshot() {
        return source.level.getBlockState(source.pos);
    }

    @Override protected void revertToSnapshot(BlockState state) {
        try {
            // Не подменять другой блок, который уже успели поставить на этом месте.
            if (drained != state && source.level.getBlockState(source.pos) == drained) {
                source.level.setBlock(source.pos, state, Block.UPDATE_ALL);
            }
        } finally {
            BUSY.remove(source);
        }
    }

    @Override protected void onRootCommit(BlockState state) {
        BUSY.remove(source);
        var sound = pickup instanceof StatefulBucketPickup block ? block.getPickupSound(state) : pickup.getPickupSound();
        sound.ifPresent(event -> source.level.playSound(null, source.pos, event, SoundSource.BLOCKS, 1, 1));
    }
}
