package mekanism.port.neo.capabilities;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import mekanism.port.bridge.EnergyBridge;
import mekanism.port.bridge.FluidBridge;
import mekanism.port.bridge.ItemBridge;
import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.energy.EnergyHandler;
import mekanism.port.neo.transfer.fluid.FluidResource;
import mekanism.port.neo.transfer.item.ItemResource;
import team.reborn.energy.api.EnergyStorage;

/** Стандартные capability, как в NeoForge; за ними — поиски API Fabric и Team Reborn Energy. */
public final class Capabilities {
    private Capabilities() {
    }

    public static final class Energy {
        public static final BlockCapability<EnergyHandler, Direction> BLOCK = BlockCapability.of(EnergyStorage.SIDED, EnergyBridge::fromFabric, EnergyBridge::toFabric);
        public static final ItemCapability<EnergyHandler, ItemAccess> ITEM = ItemCapability.of(EnergyStorage.ITEM, EnergyBridge::fromFabric, EnergyBridge::toFabric);
        public static final EntityCapability<EnergyHandler, Void> ENTITY =
                EntityCapability.createVoid(Identifier.parse("mekanism:entity_energy"), EnergyHandler.class);

        private Energy() {
        }
    }

    public static final class Item {
        public static final BlockCapability<ResourceHandler<ItemResource>, Direction> BLOCK = BlockCapability.of(ItemStorage.SIDED, ItemBridge::fromFabric, ItemBridge::toFabric);
        public static final ItemCapability<ResourceHandler<ItemResource>, ItemAccess> ITEM = ItemCapability.of(ItemStorage.ITEM, ItemBridge::fromFabric, ItemBridge::toFabric);
        public static final EntityCapability<ResourceHandler<ItemResource>, Void> ENTITY =
                EntityCapability.createVoid(Identifier.parse("mekanism:entity_items"), ResourceHandler.asClass());

        private Item() {
        }
    }

    public static final class Fluid {
        public static final BlockCapability<ResourceHandler<FluidResource>, Direction> BLOCK = BlockCapability.of(FluidStorage.SIDED, FluidBridge::fromFabric, FluidBridge::toFabric);
        public static final ItemCapability<ResourceHandler<FluidResource>, ItemAccess> ITEM = ItemCapability.of(FluidStorage.ITEM, FluidBridge::fromFabric, FluidBridge::toFabric);
        public static final EntityCapability<ResourceHandler<FluidResource>, Void> ENTITY =
                EntityCapability.createVoid(Identifier.parse("mekanism:entity_fluids"), ResourceHandler.asClass());

        private Fluid() {
        }
    }
}
