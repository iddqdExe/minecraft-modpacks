package mekanism.client;

import mekanism.api.text.ILangEntry;
import mekanism.common.base.holiday.HolidayManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import mekanism.port.fml.ModContainer;
import mekanism.port.neo.client.gui.modlist.DefaultModDisplayInfo;
import mekanism.port.neo.client.gui.modlist.ImageResource;
import org.jspecify.annotations.Nullable;

public class MekanismModDisplayInfo extends DefaultModDisplayInfo {

    private final ILangEntry translatableDisplayName;

    public MekanismModDisplayInfo(ModContainer container, ILangEntry translatableDisplayName) {
        super(container);
        this.translatableDisplayName = translatableDisplayName;
    }

    @Override
    public Component displayName() {
        //Allow translating the display name so that it can display upside down
        return translatableDisplayName.translate();
    }

    @Override
    @Nullable
    public ImageResource icon() {
        Identifier icon = HolidayManager.getCustomModIconToday();
        if (icon != null) {
            return ImageResource.packAsset(icon);
        }
        return super.icon();
    }
}