package mekanism.port.neo.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockItemTagId;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/** Ключи общих тегов обоих загрузчиков. */
public final class Tags {
    private Tags() {}

    private static Identifier common(String path) {
        return Identifier.fromNamespaceAndPath("c", path);
    }

    private static BlockItemTagId both(String path) {
        return BlockItemTagId.create(common(path), common(path));
    }

    public static final class BlockItems {
        public static final BlockItemTagId ORES = both("ores");
        public static final BlockItemTagId ORES_COPPER = both("ores/copper");
        public static final BlockItemTagId ORES_IRON = both("ores/iron");
        public static final BlockItemTagId ORES_GOLD = both("ores/gold");
    }

    public static final class Blocks {
        public static final TagKey<Block> RELOCATION_NOT_SUPPORTED = TagKey.create(Registries.BLOCK, common("relocation_not_supported"));
    }

    public static final class EntityTypes {
        public static final TagKey<EntityType<?>> TELEPORTING_NOT_SUPPORTED = TagKey.create(Registries.ENTITY_TYPE, common("teleporting_not_supported"));
    }

    public static final class DamageTypes {
        public static final TagKey<DamageType> IS_TECHNICAL = TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("neoforge", "is_technical"));
    }

    public static final class Fluids {
        public static final TagKey<Fluid> GASEOUS = TagKey.create(Registries.FLUID, common("gaseous"));
        public static final TagKey<Fluid> HIDDEN_FROM_RECIPE_VIEWERS = TagKey.create(Registries.FLUID, common("hidden_from_recipe_viewers"));
    }
}
