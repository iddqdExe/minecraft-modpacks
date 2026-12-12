package mekanism;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.BasicChemical;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalSerializationHelper;
import mekanism.api.chemical.ChemicalSerializer;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Фикстура с общим сериализатором basic и разными реестрами химикатов для каждого мира. */
public final class TestChemicals {
    public static final Identifier REDSTONE = Identifier.parse("mekanism:redstone");
    public static final Identifier CARBON = Identifier.parse("mekanism:carbon");
    public static final Identifier CHARCOAL = Identifier.parse("example:charcoal");

    private TestChemicals() {}

    public static RegistryAccess world(int tint) {
        TestBootstrap.init();
        var serializers = MekanismRegistries.CHEMICAL_SERIALIZERS;
        var basic = Identifier.parse("mekanism:basic");
        if (!serializers.containsKey(basic)) {
            Registry.register(serializers, basic, ChemicalSerializer.defaultNetwork(ChemicalSerializationHelper.DEFAULT_NETWORK_CODEC));
        }
        var registry = new MappedRegistry<>(MekanismRegistries.Keys.CHEMICAL, Lifecycle.stable());
        Registry.register(registry, ChemicalIds.EMPTY, new BasicChemical(Identifier.parse("mekanism:base"), -1, -1, 0));
        Registry.register(registry, REDSTONE, new BasicChemical(Identifier.parse("mekanism:red"), tint, tint, 9));
        Registry.register(registry, CARBON, new BasicChemical(CARBON, -1, -1, 0));
        Registry.register(registry, CHARCOAL, new BasicChemical(CHARCOAL, -1, -1, 0));
        registry.freeze();
        ((ChemicalResource.EmptyChemicalResource) ChemicalResource.EMPTY).updateEmptyHolder(registry);
        return new RegistryAccess.ImmutableRegistryAccess(List.of(registry, BuiltInRegistries.ITEM));
    }

    public static ChemicalResource resource(RegistryAccess access, Identifier id) {
        ResourceKey<Chemical> key = ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, id);
        return ChemicalResource.of(access.getOrThrow(key));
    }
}
