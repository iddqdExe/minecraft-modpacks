package com.aetherteam.aetherii.item.miscellaneous.bucket;

import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.data.resources.maps.BucketReplacement;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDataMaps;
import com.aetherteam.aetherii.item.AetherIIItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public class SkyrootBucketItem extends BucketItem {
    public final Fluid content;

    public SkyrootBucketItem(Fluid content, Properties properties) {
        super(content, properties);
        this.content = content;
    }

    public boolean accepts(BlockState state, FluidState fluid) {
        return state.is(AetherIITags.Blocks.ALLOWED_SKYROOT_BUCKET_PICKUP)
                || fluid.is(AetherIITags.Fluids.ALLOWED_SKYROOT_BUCKET_PICKUP);
    }

    public static ItemStack swapBucketType(ItemStack filledStack) {
        BucketReplacement replacement = AetherIIDataMaps.BUCKET_REPLACEMENT.get(BuiltInRegistries.ITEM.wrapAsHolder(filledStack.getItem()));
        if (replacement != null) {
            Item item = BuiltInRegistries.ITEM.getValue(replacement.bucket());
            if (item != null) {
                return filledStack.transmuteCopy(item);
            }
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack getEmptySuccessItem(ItemStack bucketStack, Player player) {
        if (player.getAbilities().instabuild) return bucketStack;
        return AetherIIItems.SKYROOT_BUCKET.getDefaultInstance();
    }
}
