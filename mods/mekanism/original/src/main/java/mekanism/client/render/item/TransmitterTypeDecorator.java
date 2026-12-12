package mekanism.client.render.item;

import java.util.IdentityHashMap;
import java.util.Map;
import mekanism.common.Mekanism;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class TransmitterTypeDecorator {
    private static final Map<Item, TransmitterTypeDecorator> ICONS = new IdentityHashMap<>();

    public static void decorate(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        var decorator = ICONS.get(stack.getItem());
        if (decorator != null) decorator.render(graphics, x, y);
    }

    public static void registerDecorators(BlockRegistryObject<?, ?>... blocks) {
        for (BlockRegistryObject<?, ?> block : blocks) {
            ICONS.put(block.asItem(), new TransmitterTypeDecorator(block.getId()));
        }
    }

    private final Identifier texture;

    private TransmitterTypeDecorator(Identifier blockId) {
        this.texture = Mekanism.rl("transmitter_icon/" + blockId.getPath());
    }

    private void render(GuiGraphicsExtractor guiGraphics, int xOffset, int yOffset) {
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, texture, xOffset, yOffset, 16, 16);
    }
}