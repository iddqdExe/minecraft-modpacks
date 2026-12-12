package mekanism.port.neo.event.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

public final class RegisterSpawnPlacementsEvent {
    public enum Operation { AND }

    /** Mekanism задаёт начальные условия только для собственных существ. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void register(EntityType<?> type, SpawnPlacementType location, Heightmap.Types heightmap,
                         SpawnPlacements.SpawnPredicate<?> predicate, Operation operation) {
        SpawnPlacements.register((EntityType<Mob>) type, location, heightmap, (SpawnPlacements.SpawnPredicate) predicate);
    }
}
