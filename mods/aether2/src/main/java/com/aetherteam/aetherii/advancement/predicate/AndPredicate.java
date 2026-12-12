package com.aetherteam.aetherii.advancement.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// В 26.3 вложенные условия читаются как карты предикатов сущности.
public record AndPredicate(EntityPredicate first, EntityPredicate second) implements EntitySubPredicate {
    public static final Codec<AndPredicate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EntityPredicate.CODEC.fieldOf("first").forGetter(AndPredicate::first),
            EntityPredicate.CODEC.fieldOf("second").forGetter(AndPredicate::second)
    ).apply(instance, AndPredicate::new));

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return first.matches(level, position, entity) && second.matches(level, position, entity);
    }
}
