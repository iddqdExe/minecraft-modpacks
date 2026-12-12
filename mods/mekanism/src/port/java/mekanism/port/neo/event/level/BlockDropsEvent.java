package mekanism.port.neo.event.level;

import mekanism.port.bus.api.ICancellableEvent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockDropsEvent implements ICancellableEvent {
    private final List<ItemEntity> drops;
    private int experience;
    private boolean canceled;

    public BlockDropsEvent(ServerLevel level, BlockPos pos, BlockState state, BlockEntity tile, List<ItemEntity> drops,
                           Entity entity, ItemStack tool) {
        this.drops = drops;
        // У автоматической добычи нет ванильного spawnAfterBreak. Вычисляем опыт руды по тем же
        // правилам, без появления сфер до подтверждения добычи и проверки улучшения механизма.
        IntProvider range = switch (state.getBlock()) {
            case DropExperienceBlock ore -> ore.xpRange;
            case RedStoneOreBlock ignored -> UniformInt.of(1, 5);
            default -> null;
        };
        if (range != null) {
            experience = EnchantmentHelper.processBlockExperience(level, tool, range.sample(level.getRandom()));
        }
    }
    public List<ItemEntity> getDrops() { return drops; }
    public int getDroppedExperience() { return experience; }
    public void setDroppedExperience(int value) { experience = value; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
