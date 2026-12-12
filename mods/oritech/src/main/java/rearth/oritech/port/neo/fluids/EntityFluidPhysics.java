package rearth.oritech.port.neo.fluids;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Порт: в NeoForge сущности знают тип жидкости вокруг себя (forgeFluidTypeHeight) и двигаются по нему. В 26.3 ваниль
 * видит только теги воды и лавы, поэтому миксины порта спрашивают тип жидкости Oritech здесь.
 */
public final class EntityFluidPhysics {
    private EntityFluidPhysics() {
    }

    /** Тип жидкости Oritech, в которую сущность погружена ногами глубже minDepth; null — вне такой жидкости. */
    @Nullable
    public static FluidType typeAt(Entity entity, double minDepth) {
        var level = entity.level();
        var pos = entity.blockPosition();
        var state = level.getFluidState(pos);
        var type = FluidType.forEntityPhysics(state);
        if (type == null) return null;
        var surface = pos.getY() + state.getHeight(level, pos);
        return surface - entity.getY() > minDepth ? type : null;
    }
}
