package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.port.pack.LocalPack;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

// Общая точка обнаружения и для выделенного сервера, и для клиента. ReloadListener для измерений уже опаздывает.
@Mixin(BuiltInPackSource.class)
abstract class BuiltInPackSourceMixin {
    @Shadow @Final private PackType packType;

    @Inject(method = "loadPacks", at = @At("RETURN"))
    private void aetherII$addLocalPack(Consumer<Pack> output, CallbackInfo ci) {
        output.accept(LocalPack.create(packType));
    }
}
