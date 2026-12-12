package mekanism.common.recipe.condition;

import mekanism.api.MekanismAPI;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.Identifier;

public class MekanismRecipeConditions {

    public static final ResourceConditionType<ConditionExistsCondition> CONDITION_EXISTS = ResourceConditionType.create(
          Identifier.fromNamespaceAndPath(MekanismAPI.MEKANISM_MODID, "condition_exists"), ConditionExistsCondition.makeCodec());
    public static final ResourceConditionType<ModVersionLoadedCondition> MOD_VERSION_LOADED = ResourceConditionType.create(
          Identifier.fromNamespaceAndPath(MekanismAPI.MEKANISM_MODID, "mod_version_loaded"), ModVersionLoadedCondition.makeCodec());

    public static void register() {
        ResourceConditions.register(CONDITION_EXISTS);
        ResourceConditions.register(MOD_VERSION_LOADED);
    }
}
