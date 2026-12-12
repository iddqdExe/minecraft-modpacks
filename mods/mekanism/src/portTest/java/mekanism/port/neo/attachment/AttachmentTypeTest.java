package mekanism.port.neo.attachment;

import com.mojang.serialization.Codec;
import java.util.IdentityHashMap;
import java.util.Map;
import mekanism.TestBootstrap;
import mekanism.port.neo.common.util.ValueIOSerializable;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentTypeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    private static final class State implements ValueIOSerializable {
        int amount;
        @Override public void serialize(ValueOutput out) { out.putInt("amount", amount); }
        @Override public void deserialize(ValueInput in) { amount = in.read("amount", Codec.INT).orElse(0); }
    }

    @SuppressWarnings("unchecked")
    private static final class Target implements AttachmentTarget {
        final Map<net.fabricmc.fabric.api.attachment.v1.AttachmentType<?>, Object> data = new IdentityHashMap<>();
        @Override public <A> A getAttached(net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> type) {
            return (A) data.get(type);
        }
        @Override public <A> A setAttached(net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> type, A value) {
            return (A) data.put(type, value);
        }
        @Override public <A> A removeAttached(net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> type) {
            return (A) data.remove(type);
        }
    }

    @Test
    void valueIoUsesNbtAndReportsMalformedData() {
        var codec = AttachmentType.valueCodec(State::new, () -> RegistryAccess.EMPTY);
        var original = new State();
        original.amount = 97;
        var tag = (CompoundTag) codec.encodeStart(NbtOps.INSTANCE, original).getOrThrow();
        assertEquals(97, tag.getIntOr("amount", -1));
        var loaded = codec.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertNotSame(original, loaded);
        assertEquals(97, loaded.amount);
        tag.putString("amount", "wrong type");
        assertTrue(codec.parse(NbtOps.INSTANCE, tag).isError());
    }

    @Test
    void retainedValuesAreScopedToOneTarget() {
        var mutable = AttachmentType.serializable(State::new).build();
        var key = Identifier.fromNamespaceAndPath("mekanism_test", "state");
        mutable.bind(key);
        assertThrows(IllegalStateException.class, () -> mutable.bind(key));
        var a = new Target();
        var b = new Target();
        assertNull(mutable.getExistingDataOrNull(a));
        mutable.getData(a).amount = 17;
        assertSame(mutable.getExistingDataOrNull(a), mutable.getData(a));
        assertEquals(17, mutable.getData(a).amount);
        assertEquals(0, mutable.getData(b).amount);
    }

    @Test
    void defaultsAreNotStoredAndResetRemovesValue() {
        var version = AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("version"), i -> i > 0).build();
        version.bind(Identifier.fromNamespaceAndPath("mekanism_test", "version"));
        var target = new Target();
        assertEquals(0, version.getData(target));
        assertNull(version.getExistingDataOrNull(target));
        version.setData(target, 5);
        assertEquals(5, version.getExistingDataOrNull(target));
        version.setData(target, 0);
        assertNull(version.getExistingDataOrNull(target));
    }
}
