package owmii.powah.entity;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import owmii.powah.Powah;
import owmii.powah.lib.registry.Registrar;

public class Entities {
    public static final Registrar<EntityType<?>> DR = Registrar.create(BuiltInRegistries.ENTITY_TYPE, Powah.MOD_ID);

    public static final Supplier<EntityType<ChargedSnowballEntity>> CHARGED_SNOWBALL = DR.register("charged_snowball", () -> {
        return EntityType.Builder.<ChargedSnowballEntity>of(ChargedSnowballEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).updateInterval(10)
                .clientTrackingRange(64).build(ResourceKey.create(Registries.ENTITY_TYPE, Powah.id("charged_snowball")));
    });
}
