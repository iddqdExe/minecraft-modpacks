package mekanism.client.key;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;

public class MekKeyBinding extends KeyMapping {

    @Nullable
    private final BiConsumer<KeyMapping, Boolean> onKeyDown;
    @Nullable
    private final Consumer<KeyMapping> onKeyUp;
    @Nullable
    private final BooleanSupplier toggleable;
    private final boolean repeating;
    private boolean lastState;

    MekKeyBinding(String description, KeyMappingContext keyConflictContext, InputConstants.Key key, KeyMapping.Category category,
          @Nullable BiConsumer<KeyMapping, Boolean> onKeyDown, @Nullable Consumer<KeyMapping> onKeyUp, @Nullable BooleanSupplier toggleable, boolean repeating) {
        super(description, key.getType(), key.getValue(), category);
        this.context = keyConflictContext;
        this.onKeyDown = onKeyDown;
        this.onKeyUp = onKeyUp;
        this.toggleable = toggleable;
        this.repeating = repeating;
    }

    final KeyMappingContext context;

    private boolean isConflictContextAndModifierActive() {
        return context.isActive(net.minecraft.client.Minecraft.getInstance());
    }

    private boolean isToggleable() {
        return toggleable != null && toggleable.getAsBoolean();
    }

    @Override
    public void setDown(boolean value) {
        if (isToggleable()) {
            //If it is a toggleable keybinding mimic the behavior of vanilla's toggleable keybinding
            if (value && isConflictContextAndModifierActive()) {
                super.setDown(!this.isDown());
            }
        } else {
            super.setDown(value);
        }
        //Note: We check the state based on isDown instead of value, as the value may be wrong depending on the conflict context
        boolean state = isDown();
        if (state != lastState || (state && repeating)) {
            if (state) {
                if (onKeyDown != null) {
                    onKeyDown.accept(this, lastState);
                }
            } else if (onKeyUp != null) {
                onKeyUp.accept(this);
            }
            lastState = state;
        }
    }

    @Override
    public boolean isDown() {
        return super.isDown() && (isConflictContextAndModifierActive() || isToggleable());
    }
}