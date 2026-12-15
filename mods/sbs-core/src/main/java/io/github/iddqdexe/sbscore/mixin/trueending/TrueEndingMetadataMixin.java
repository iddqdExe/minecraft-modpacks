package io.github.iddqdexe.sbscore.mixin.trueending;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.server.packs.PackType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Метаданные одного ресурспака на входе в ванильные кодеки. Датапаку старые поля нужны. */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.resource.pack.ModNioPackResources", remap = false)
abstract class TrueEndingMetadataMixin {
	@Shadow @Final private String id;
	@Shadow @Final private ModContainer mod;
	@Shadow @Final private PackType type;

	@ModifyArg(method = "getMetadataSection", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/server/packs/resources/ResourceMetadata;fromJsonStream(Ljava/io/InputStream;)Lnet/minecraft/server/packs/resources/ResourceMetadata;"),
			index = 0, allow = 1)
	private InputStream sbsCore$clientFormats(InputStream original) {
		if (type != PackType.CLIENT_RESOURCES || !"mr_true_ending".equals(id)
				|| !"1-v1.1.4d".equals(mod.getMetadata().getVersion().getFriendlyString())) return original;

		// В 1.1.4d все диапазоны уже заданы через min_format и max_format.
		var metadata = JsonParser.parseReader(new InputStreamReader(original, StandardCharsets.UTF_8)).getAsJsonObject();
		var pack = metadata.getAsJsonObject("pack");
		pack.remove("pack_format");
		pack.remove("supported_formats");
		for (var entry : metadata.getAsJsonObject("overlays").getAsJsonArray("entries")) {
			entry.getAsJsonObject().remove("formats");
		}
		return new ByteArrayInputStream(metadata.toString().getBytes(StandardCharsets.UTF_8));
	}
}
