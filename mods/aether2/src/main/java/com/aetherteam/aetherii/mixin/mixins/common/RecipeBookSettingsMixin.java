package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.inventory.AetherBookSettings;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.stats.RecipeBookSettings;
import net.minecraft.stats.RecipeBookSettings.TypeSettings;
import net.minecraft.world.inventory.RecipeBookType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.function.UnaryOperator;

@Mixin(RecipeBookSettings.class)
abstract class RecipeBookSettingsMixin {
    @Shadow @Final @Mutable public static MapCodec<RecipeBookSettings> MAP_CODEC;
    @Shadow @Final @Mutable public static StreamCodec<FriendlyByteBuf, RecipeBookSettings> STREAM_CODEC;

    @Unique
    private final EnumMap<RecipeBookType, TypeSettings> aetherII$settings = new EnumMap<>(RecipeBookType.class);

    static {
        MAP_CODEC = AetherBookSettings.persistent(MAP_CODEC);
        STREAM_CODEC = AetherBookSettings.synced(STREAM_CODEC);
    }

    // В 26.3 ванильные switch исчерпывают только четыре исходных типа книги.
    @Inject(method = "getSettings", at = @At("HEAD"), cancellable = true)
    private void aetherII$get(RecipeBookType type, CallbackInfoReturnable<TypeSettings> cir) {
        if (AetherBookSettings.owns(type)) {
            cir.setReturnValue(aetherII$settings.getOrDefault(type, TypeSettings.DEFAULT));
        }
    }

    @Inject(method = "updateSettings", at = @At("HEAD"), cancellable = true)
    private void aetherII$update(RecipeBookType type, UnaryOperator<TypeSettings> update, CallbackInfo ci) {
        if (AetherBookSettings.owns(type)) {
            aetherII$settings.put(type, update.apply(aetherII$settings.getOrDefault(type, TypeSettings.DEFAULT)));
            ci.cancel();
        }
    }

    @Inject(method = "copy", at = @At("RETURN"))
    private void aetherII$copy(CallbackInfoReturnable<RecipeBookSettings> cir) {
        AetherBookSettings.copy((RecipeBookSettings) (Object) this, cir.getReturnValue());
    }

    @Inject(method = "replaceFrom", at = @At("RETURN"))
    private void aetherII$replace(RecipeBookSettings source, CallbackInfo ci) {
        AetherBookSettings.copy(source, (RecipeBookSettings) (Object) this);
    }
}
