package com.aetherteam.cumulus.mixin.mixins.client.accessor;

import net.minecraft.client.renderer.CubeMap;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CubeMap.class)
public interface CubeMapAccessor {
    @Accessor("location")
    Identifier cumulus$getLocation();
}
