package mekanism.port.testframework.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkMap.class)
public interface ChunkMapAccess {
    @Invoker("processUnloads")
    void mekanismtests$processUnloads(BooleanSupplier hasTime);
}
