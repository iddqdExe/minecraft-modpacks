package mekanism.common.recipe.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.api.SerializationConstants;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.resources.RegistryOps;
import org.jspecify.annotations.Nullable;

public record ModVersionLoadedCondition(String modid, String minVersion) implements ResourceCondition {

    @Override
    public boolean test(RegistryOps.@Nullable RegistryInfoLookup context) {
        var installed = FabricLoader.getInstance().getModContainer(modid);
        if (installed.isEmpty()) return false;
        try {
            return installed.get().getMetadata().getVersion().compareTo(Version.parse(minVersion)) >= 0;
        } catch (VersionParsingException invalid) {
            return false;
        }
    }

    @Override
    public ResourceConditionType<?> getType() {
        return MekanismRecipeConditions.MOD_VERSION_LOADED;
    }

    public static MapCodec<ModVersionLoadedCondition> makeCodec() {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
              Codec.STRING.fieldOf(SerializationConstants.MODID).forGetter(ModVersionLoadedCondition::modid),
              Codec.STRING.fieldOf(SerializationConstants.VERSION).forGetter(ModVersionLoadedCondition::minVersion)
        ).apply(instance, ModVersionLoadedCondition::new));
    }
}
