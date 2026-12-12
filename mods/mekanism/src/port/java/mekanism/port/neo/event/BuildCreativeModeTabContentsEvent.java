package mekanism.port.neo.event;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public record BuildCreativeModeTabContentsEvent(ResourceKey<CreativeModeTab> getTabKey,
                                                FabricCreativeModeTabOutput output) implements CreativeModeTab.Output {
    public static void register(Consumer<BuildCreativeModeTabContentsEvent> listener) {
        CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, output) ->
            BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).ifPresent(key ->
                listener.accept(new BuildCreativeModeTabContentsEvent(key, output))));
    }

    public CreativeModeTab.ItemDisplayParameters getParameters() {
        return output.getContext();
    }

    @Override
    public void accept(ItemStack stack, CreativeModeTab.TabVisibility visibility) {
        output.accept(stack, visibility);
    }
}
