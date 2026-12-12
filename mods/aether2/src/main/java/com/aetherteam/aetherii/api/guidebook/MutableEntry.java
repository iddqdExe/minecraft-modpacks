package com.aetherteam.aetherii.api.guidebook;

import net.minecraft.core.Holder;

import java.util.Map;

public interface MutableEntry {
    Holder<? extends GuidebookEntry> getEntry();

    Map<String, GuidebookEntry.Info> getClientValues();

    default boolean markVisibleAsViewed() {
        boolean changed = false;
        for (var info : getClientValues().values()) {
            if (info.isVisible() && !info.isViewed()) {
                info.view();
                changed = true;
            }
        }
        return changed;
    }
}
