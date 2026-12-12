package com.aetherteam.aetherii.item.miscellaneous;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.gameevent.GameEvent;

public class SliderSpawnEggItem extends SpawnEggItem {

    public SliderSpawnEggItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext click) {
        if (!(click.getLevel() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        var stack = click.getItemInHand();
        var type = SpawnEggItem.getType(stack);
        var pos = click.getClickedPos();
        var state = world.getBlockState(pos);
        var player = click.getPlayer();
        // У Слайдера расход одинаков в обоих режимах, включая установку в спавнер.
        if (world.getBlockEntity(pos) instanceof Spawner cage) {
            cage.setEntityId(type, world.getRandom());
            world.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_ALL);
            world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        } else {
            var face = click.getClickedFace();
            boolean offset = !state.getCollisionShape(world, pos).isEmpty();
            int y = pos.getY() + (offset ? face.getStepY() : 0);
            var point = click.getClickLocation();
            var center = BlockPos.containing(point.x + 0.5, y, point.z + 0.5);
            var slider = type.spawn(world, stack, player, center, EntitySpawnReason.SPAWN_ITEM_USE,
                    true, offset && face == Direction.UP);
            if (slider == null) return InteractionResult.SUCCESS;
            world.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
        }
        stack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
