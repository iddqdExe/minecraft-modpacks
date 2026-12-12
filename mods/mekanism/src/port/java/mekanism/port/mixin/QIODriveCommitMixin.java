package mekanism.port.mixin;

import mekanism.common.content.qio.QIODriveData;
import mekanism.common.content.qio.QIODriveData.QIODriveKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(QIODriveData.class)
abstract class QIODriveCommitMixin {
    @Shadow @Final private QIODriveKey key;

    // Оригинал сохраняет диск при изменении счётчиков. Обмен разных стопок
    // одного размера может изменить только карту UUID, диск уже можно снять.
    @Inject(method = "onRootCommit(Lmekanism/common/content/qio/QIODriveData$Snapshot;)V", at = @At("TAIL"))
    private void mekanism$saveExchange(QIODriveData.Snapshot before, CallbackInfo ci) {
        var drive = (QIODriveData) (Object) this;
        if (before.itemCount() == drive.getTotalCount() && before.itemTypes() == drive.getTotalTypes()) {
            key.save(drive);
        }
    }
}
