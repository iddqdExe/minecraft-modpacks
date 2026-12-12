package mekanism.port.testframework;

import mekanism.port.neo.capabilities.BlockCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

public abstract class ExtendedGameTestHelper extends GameTestHelper {
    protected ExtendedGameTestHelper(GameTestInfo info) {
        super(info);
    }

    public ParametrizedGameTestSequence<Void> sequence() {
        return new ParametrizedGameTestSequence<>(startSequence());
    }

    public <T extends BlockEntity> T getBlockEntity(int x, int y, int z, Class<T> type) {
        return getBlockEntity(new BlockPos(x, y, z), type);
    }

    public <T, C> T getCapability(BlockCapability<T, C> capability, BlockPos pos, C context) {
        return capability.getCapability(getLevel(), absolutePos(pos), context);
    }

    public <T, C> T requireCapability(BlockCapability<T, C> capability, BlockPos pos, C context) {
        var result = getCapability(capability, pos, context);
        assertNotNull(result, "Missing " + capability.name() + " at " + pos);
        return result;
    }

    public void assertNotNull(Object value, String message) {
        assertTrue(value != null, message);
    }

    public static boolean isPatched(DataComponentPatch patch, DataComponentType<?> type) {
        var changes = patch.split();
        return changes.added().get(type) != null || changes.removed().contains(type);
    }

    public void assertContainerEmpty(int x, int y, int z) {
        assertContainerEmpty(new BlockPos(x, y, z));
    }

    public void assertContainerContains(int x, int y, int z, Item item) {
        assertContainerContains(new BlockPos(x, y, z), item);
    }

    public void fail(String reason, BlockPos pos) {
        fail(Component.literal(reason), pos);
    }

    public Player makeMockPlayer() {
        return makeMockPlayer(GameType.CREATIVE);
    }

    protected Player makeTickingMockServerPlayerInLevel(GameType mode) {
        var player = makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        return player;
    }

    public abstract void useOn(BlockPos pos, ItemStack stack, Player player, Direction direction);
    public abstract void useBlock(BlockPos pos, Player player, ItemStack stack, Direction direction);
}
