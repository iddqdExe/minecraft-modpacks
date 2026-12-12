package mekanism.port.neo.event;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import mekanism.port.neo.common.tooltip.TooltipAppender;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/** Порядок относительно других полей Mekanism сохраняется. В Fabric ItemTooltipCallback
 *  получает готовый ванильный список, поэтому вставка внутрь его секций недоступна. */
public final class RegisterTooltipAppendersEvent {
    private record Entry(DataComponentType<?> component, TooltipAppender appender) {}
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static int index(DataComponentType<?> component) {
        for (int i = 0; i < ENTRIES.size(); i++) {
            if (ENTRIES.get(i).component == component) return i;
        }
        return -1;
    }

    public void registerComponentAppenderBefore(Supplier<? extends DataComponentType<?>> type,
                                                DataComponentType<?> anchor, TooltipAppender appender) {
        int position = index(anchor);
        ENTRIES.add(position < 0 ? ENTRIES.size() : position, new Entry(type.get(), appender));
    }

    public void registerComponentAppenderAfter(Supplier<? extends DataComponentType<?>> type,
                                               DataComponentType<?> anchor, TooltipAppender appender) {
        int position = index(anchor);
        ENTRIES.add(position < 0 ? ENTRIES.size() : position + 1, new Entry(type.get(), appender));
    }

    public void registerComponentAppenderBeforeAll(Supplier<? extends DataComponentType<?>> type, TooltipAppender appender) {
        // Предшественники этого поля Mekanism регистрирует первыми.
        ENTRIES.add(new Entry(type.get(), appender));
    }

    public void registerComponentAppenderAfterAll(Supplier<? extends DataComponentType<?>> type, TooltipAppender appender) {
        ENTRIES.add(new Entry(type.get(), appender));
    }

    public static void append(ItemStack stack, Item.TooltipContext context, @Nullable Player player,
                              TooltipFlag flag, Consumer<Component> output) {
        TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        if (!display.hideTooltip()) {
            for (Entry entry : ENTRIES) entry.appender.append(stack, context, display, player, flag, output);
        }
    }
}
