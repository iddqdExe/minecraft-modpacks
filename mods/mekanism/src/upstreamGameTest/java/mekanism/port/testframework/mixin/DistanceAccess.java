package mekanism.port.testframework.mixin;

import java.util.Set;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.DistanceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Доступ по gametest_ats.cfg активен только в серверном тестовом моде. */
@Mixin(DistanceManager.class)
public interface DistanceAccess {
    @Invoker("getChunk")
    ChunkHolder mekanismtests$getChunk(long pos);

    @Invoker("updateChunkScheduling")
    ChunkHolder mekanismtests$update(long pos, int level, ChunkHolder current, int oldLevel);

    @Accessor("chunksToUpdateFutures")
    Set<ChunkHolder> mekanismtests$pending();
}
