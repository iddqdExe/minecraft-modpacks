package mekanism.common.lib.radiation;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import mekanism.api.SerializationConstants;
import mekanism.common.Mekanism;
import mekanism.common.lib.math.voxel.VoxelCuboid;
import mekanism.common.registries.MekanismAttachmentTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueOutput.TypedOutputList;
import mekanism.port.bus.api.SubscribeEvent;
import mekanism.port.fml.common.EventBusSubscriber;
import mekanism.port.neo.common.util.ValueIOSerializable;
import mekanism.port.neo.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = Mekanism.MODID)
public class MeltdownLevelData implements ValueIOSerializable {

    private final List<Meltdown> meltdowns = new ArrayList<>();

    public void createMeltdown(VoxelCuboid bounds, double magnitude, double chance, float radius, UUID multiblockID) {
        meltdowns.add(new Meltdown(bounds, magnitude, chance, radius, multiblockID));
    }

    @SubscribeEvent
    public static void tickWorld(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            MeltdownLevelData existingData = MekanismAttachmentTypes.MELTDOWN_DATA.get().getExistingDataOrNull(level);
            if (existingData != null) {
                existingData.tick(level);
            }
        }
    }

    public void tick(ServerLevel world) {
        if (meltdowns.isEmpty()) {
            return;
        }
        //noinspection Java8CollectionRemoveIf - We can't replace it with removeIf as it has a capturing lambda
        for (Iterator<Meltdown> iterator = meltdowns.iterator(); iterator.hasNext(); ) {
            Meltdown meltdown = iterator.next();
            if (meltdown.update(world)) {
                iterator.remove();
            }
        }
    }

    @Override
    public void deserialize(ValueInput input) {
        for (Meltdown meltdown : input.listOrEmpty(SerializationConstants.VALUE, Meltdown.CODEC)) {
            this.meltdowns.add(meltdown);
        }
    }

    @Override
    public void serialize(ValueOutput output) {
        if (!meltdowns.isEmpty()) {
            TypedOutputList<Meltdown> meltdownOutput = output.list(SerializationConstants.VALUE, Meltdown.CODEC);
            for (Meltdown meltdown : meltdowns) {
                meltdownOutput.add(meltdown);
            }
        }
    }
}
