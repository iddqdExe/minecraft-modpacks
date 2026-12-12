package mekanism.client;

import static mekanism.machine.InfuserBlockEntity.TANK_CAPACITY;
import static mekanism.machine.InfuserBlockEntity.TICKS;

import mekanism.menu.InfuserMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Компоновка слотов и шкал оригинала, справа — управление гранями относительно фасада машины. */
final class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    private static final int TEXT = 0xFF404040;
    private static final String[] SIDES = {"front", "left", "right", "back", "top", "bottom"};
    private static final String[] CHANNELS = {"items", "energy", "chemical"};
    private static final String[] MODES = {"off", "in", "out", "both", "extra", "power"};
    private static final String[] SIGNALS = {"ignored", "high", "low"};
    private static final Identifier BASE = sprite("base");
    private static final Identifier NORMAL = sprite("slot/normal");
    private static final Identifier[] SLOTS = {sprite("slot/extra"), sprite("slot/input"), sprite("slot/output"), sprite("slot/power")};
    private static final Identifier POWER = sprite("slot/overlay/power");
    private static final Identifier BAR = sprite("bar/base");
    private static final Identifier CHARGE = sprite("bar/vertical_power");
    private static final Identifier ARROW = sprite("progress/right/empty");
    private static final Identifier PROGRESS = sprite("progress/right/full");

    private final Button[] sides = new Button[6];
    private Button selector, eject, redstone, dump;
    private int channel;

    InfuserScreen(InfuserMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 296, 176);
    }

    private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath("mekanism", path);
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("gui.mekanism.infuser." + key, args);
    }

    @Override
    protected void init() {
        super.init();
        dump = addRenderableWidget(Button.builder(label("dump"), b -> send(InfuserMenu.DUMP))
                .bounds(leftPos + 16, topPos + 54, 20, 15).tooltip(Tooltip.create(label("dump_hint"))).build());
        selector = addRenderableWidget(Button.builder(Component.empty(), b -> {
            channel = (channel + 1) % CHANNELS.length;
            refreshButtons();
        }).bounds(leftPos + 184, topPos + 6, 106, 18).tooltip(Tooltip.create(label("channel_hint"))).build());
        for (int i = 0; i < sides.length; i++) {
            int side = i;
            sides[i] = addRenderableWidget(Button.builder(Component.empty(), b -> send(channel * 6 + side))
                    .bounds(leftPos + 228, topPos + 27 + i * 17, 62, 16)
                    .tooltip(Tooltip.create(label("side_hint", label("side." + SIDES[i])))).build());
        }
        eject = addRenderableWidget(Button.builder(Component.empty(), b -> send(InfuserMenu.EJECT))
                .bounds(leftPos + 184, topPos + 131, 106, 18).build());
        redstone = addRenderableWidget(Button.builder(Component.empty(), b -> send(InfuserMenu.REDSTONE))
                .bounds(leftPos + 184, topPos + 151, 106, 18).build());
        refreshButtons();
    }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    @Override
    protected void containerTick() {
        if (!menu.stillValid(minecraft.player)) {
            onClose();
            return;
        }
        refreshButtons();
    }

    private void refreshButtons() {
        dump.active = menu.data(2) > 0;
        selector.setMessage(label("channel." + CHANNELS[channel]));
        for (int i = 0; i < sides.length; i++) {
            int mode = menu.data(4 + channel * 6 + i);
            sides[i].setMessage(label("mode." + MODES[Math.clamp(mode, 0, MODES.length - 1)]));
        }
        eject.setMessage(label(menu.data(22) == 1 ? "eject_on" : "eject_off"));
        redstone.setMessage(label("redstone." + SIGNALS[Math.clamp(menu.data(23), 0, SIGNALS.length - 1)]));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        int x = leftPos;
        int y = topPos;
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, BASE, x, y, 176, imageHeight);
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, BASE, x + 178, y, 118, imageHeight);
        for (var slot : menu.slots) {
            var sprite = slot.index < SLOTS.length ? SLOTS[slot.index] : NORMAL;
            gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x + slot.x - 1, y + slot.y - 1, 18, 18);
            if (slot.index == 3 && !slot.hasItem()) {
                gui.blitSprite(RenderPipelines.GUI_TEXTURED, POWER, x + slot.x - 1, y + slot.y - 1, 18, 18);
            }
        }
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, x + 72, y + 47, 32, 8);
        int width = Math.clamp(menu.data(1) * 32 / TICKS, 0, 32);
        if (width > 0) {
            gui.blitSprite(RenderPipelines.GUI_TEXTURED, PROGRESS, 32, 8, 0, 0, x + 72, y + 47, width, 8);
        }

        gui.blitSprite(RenderPipelines.GUI_TEXTURED, BAR, x + 7, y + 15, 6, 54);
        gui.blitSprite(RenderPipelines.GUI_TEXTURED, BAR, x + 164, y + 15, 6, 54);
        var stored = menu.syncedTank();
        int fill = barHeight(stored.amount(), TANK_CAPACITY);
        if (fill > 0) {
            var chemical = stored.resource().typeHolder().value();
            var icon = gui.getSprite(new SpriteId(TextureAtlas.LOCATION_BLOCKS, chemical.icon()));
            gui.enableScissor(x + 8, y + 68 - fill, x + 12, y + 68);
            for (int offset = 0; offset < fill; offset += 16) {
                gui.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x + 8, y + 52 - offset, 16, 16, chemical.tint());
            }
            gui.disableScissor();
        }
        int charge = barHeight(menu.energy(), menu.capacity());
        if (charge > 0) gui.blitSprite(RenderPipelines.GUI_TEXTURED, CHARGE, x + 165, y + 68 - charge, 4, charge);
    }

    private static int barHeight(long amount, long capacity) {
        if (capacity <= 0 || amount <= 0) return 0;
        return Math.clamp((amount * 52 + capacity - 1) / capacity, 1, 52);
    }

    private Component chemicalText() {
        var stored = menu.syncedTank();
        if (stored.isEmpty()) return label("empty");
        var key = stored.resource().id().toLanguageKey("chemical");
        return label("tank", Component.translatable(key), stored.amount(), TANK_CAPACITY);
    }

    private Component energyText() {
        return label("stored", menu.energy(), menu.capacity());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        centered(gui, title, 88, 6, 164);
        centered(gui, energyText(), 88, 20, 146);
        centered(gui, label("percent", menu.data(1) * 100 / TICKS), 88, 35, 38);
        centered(gui, chemicalText(), 99, 64, 124);
        gui.text(font, playerInventoryTitle, 8, 82, TEXT, false);
        for (int i = 0; i < sides.length; i++) {
            gui.text(font, label("side." + SIDES[i]), 184, 31 + i * 17, TEXT, false);
        }
    }

    private void centered(GuiGraphicsExtractor gui, Component text, int x, int y, int width) {
        String value = text.getString();
        if (font.width(value) > width) value = font.plainSubstrByWidth(value, width - font.width("…")) + "…";
        gui.text(font, value, x - font.width(value) / 2, y, TEXT, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor gui, int x, int y) {
        super.extractTooltip(gui, x, y);
        if (hoveredSlot != null && hoveredSlot.index < SLOTS.length && !hoveredSlot.hasItem()) {
            gui.setTooltipForNextFrame(font, label("slot." + hoveredSlot.index), x, y);
        } else if (isHovering(7, 15, 6, 54, x, y) || isHovering(38, 63, 124, 10, x, y)) {
            gui.setTooltipForNextFrame(font, chemicalText(), x, y);
        } else if (isHovering(164, 15, 6, 54, x, y) || isHovering(15, 20, 146, 10, x, y)) {
            gui.setTooltipForNextFrame(font, energyText(), x, y);
        } else if (isHovering(72, 47, 32, 8, x, y)) {
            gui.setTooltipForNextFrame(font, label("ticks", menu.data(1), TICKS), x, y);
        }
    }
}
