package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mekanism.common.network.to_client.container.property.resource.ItemResourcePropertyData;
import mekanism.port.neo.transfer.item.ItemResource;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemResourcePropertyData.class)
abstract class ItemResourcePropertyMixin {
    // Карта запасов сборщика передаёт все ячейки, включая пустые.
    // Для переноса рецепта и данных QIO остаётся обязательный ItemResource.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "FIELD",
            target = "Lmekanism/port/neo/transfer/item/ItemResource;STREAM_CODEC:Lnet/minecraft/network/codec/StreamCodec;"))
    private static StreamCodec<RegistryFriendlyByteBuf, ItemResource> mekanism$stockSlot(StreamCodec<RegistryFriendlyByteBuf, ItemResource> original) {
        return ItemResource.OPTIONAL_STREAM_CODEC;
    }
}
