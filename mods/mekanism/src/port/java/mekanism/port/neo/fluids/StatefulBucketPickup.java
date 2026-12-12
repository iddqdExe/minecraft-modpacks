package mekanism.port.neo.fluids;

import java.util.Optional;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;

/** Выбор звука по состоянию до удаления жидкости. */
public interface StatefulBucketPickup extends BucketPickup {
    Optional<SoundEvent> getPickupSound(BlockState state);
}
