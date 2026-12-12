package rearth.oritech.port.neo.common.util;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Объект, который сам пишет и читает своё состояние в ValueOutput/ValueInput. */
public interface ValueIOSerializable {
    void serialize(ValueOutput output);

    void deserialize(ValueInput input);
}
