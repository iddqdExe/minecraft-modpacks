package mekanism.common.recipe.condition;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import mekanism.api.SerializationConstants;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.resources.RegistryOps;
import org.jspecify.annotations.Nullable;

public record ConditionExistsCondition(@Nullable ResourceCondition condition) implements ResourceCondition {

    private static final ConditionExistsCondition DOES_NOT_EXIST = new ConditionExistsCondition(null);

    @Override
    public boolean test(RegistryOps.@Nullable RegistryInfoLookup context) {
        return condition != null && condition.test(context);
    }

    @Override
    public String toString() {
        return "condition_exists(" + condition + ")";
    }

    @Override
    public ResourceConditionType<?> getType() {
        return MekanismRecipeConditions.CONDITION_EXISTS;
    }

    public static MapCodec<ConditionExistsCondition> makeCodec() {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
              CODEC.lenientOptionalFieldOf(SerializationConstants.CONDITION).forGetter(condition -> Optional.ofNullable(condition.condition()))
        ).apply(instance, condition -> condition.map(ConditionExistsCondition::new).orElse(DOES_NOT_EXIST)));
    }
}
