package mekanism.port.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Fabric Recipe API строит индекс до SERVER_STARTING и до конца /reload.
@Mixin(value = RecipeMap.class, priority = 1100)
public interface RecipeMapMixin {
    @Accessor("bySyncedSerializer")
    Map<RecipeSerializer<?>, List<RecipeHolder<?>>> mekanism$serializerIndex();
}
