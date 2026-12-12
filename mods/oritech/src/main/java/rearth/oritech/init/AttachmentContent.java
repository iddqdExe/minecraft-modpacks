package rearth.oritech.init;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import rearth.oritech.Oritech;
import rearth.oritech.api.networking.NetworkManager;
import rearth.oritech.block.entity.augmenter.api.Augment;

import java.util.HashMap;
import java.util.Map;

public class AttachmentContent {

    // Порт: Fabric Data Attachment API вместо AttachmentType NeoForge. Синхронизация — всем, кто видит игрока (как sync() NeoForge).
    public static final AttachmentType<GlobalPos> PORTAL_TARGET = AttachmentRegistry.create(Oritech.id("portal_target"), builder -> builder
            .initializer(() -> GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO))
            .syncWith(GlobalPos.STREAM_CODEC, AttachmentSyncPredicate.all())
            .persistent(GlobalPos.CODEC)
            .copyOnDeath());

    @SuppressWarnings("unchecked")
    public static final AttachmentType<Map<Identifier, Augment.AugmentState>> ACTIVE_AUGMENTS = AttachmentRegistry.create(Oritech.id("playeraugments"), builder -> builder
            .initializer(() -> new HashMap<Identifier, Augment.AugmentState>())
            .syncWith(ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, NetworkManager.getAutoCodec(Augment.AugmentState.class)), AttachmentSyncPredicate.all())
            .persistent(Codec.unboundedMap(Identifier.CODEC, Augment.AugmentState.CODEC).fieldOf("augments").codec())
            .copyOnDeath());

    public static final AttachmentType<Boolean> ZIPLINING_STATE = AttachmentRegistry.create(Oritech.id("ziplining"), builder -> builder
            .initializer(() -> false)
            .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
            .persistent(Codec.BOOL.fieldOf("ziplining").codec())
            .copyOnDeath());

    // Порт: замена player.getPersistentData() NeoForge для отката касания странной материи; не сохраняется
    public static final AttachmentType<Long> STRANGE_MATTER_NEXT_CONTACT = AttachmentRegistry.create(Oritech.id("strange_matter_next_contact"));

    /** Загрузка класса регистрирует типы; вызывать из инициализатора мода. */
    public static void init() {
    }
}
