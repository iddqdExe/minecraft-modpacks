package rearth.oritech.port.neo.capabilities;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import rearth.oritech.port.bridge.EnergyBridge;
import rearth.oritech.port.bridge.FluidBridge;
import rearth.oritech.port.bridge.ItemBridge;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.access.ItemAccess;
import rearth.oritech.port.neo.transfer.energy.EnergyHandler;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import team.reborn.energy.api.EnergyStorage;

/** Стандартные capability, как в NeoForge; за ними — поиски API Fabric и Team Reborn Energy. */
public final class Capabilities {
    private Capabilities() {
    }

    public static final class Energy {
        public static final BlockCapability<EnergyHandler, Direction> BLOCK = BlockCapability.of(EnergyStorage.SIDED, EnergyBridge::fromFabric, EnergyBridge::toFabric);
        public static final ItemCapability<EnergyHandler, ItemAccess> ITEM = ItemCapability.of(EnergyStorage.ITEM, EnergyBridge::fromFabric, EnergyBridge::toFabric);

        private Energy() {
        }
    }

    public static final class Item {
        public static final BlockCapability<ResourceHandler<ItemResource>, Direction> BLOCK = BlockCapability.of(ItemStorage.SIDED, ItemBridge::fromFabric, ItemBridge::toFabric);
        public static final ItemCapability<ResourceHandler<ItemResource>, ItemAccess> ITEM = ItemCapability.of(ItemStorage.ITEM, ItemBridge::fromFabric, ItemBridge::toFabric);

        private Item() {
        }
    }

    public static final class Fluid {
        public static final BlockCapability<ResourceHandler<FluidResource>, Direction> BLOCK = BlockCapability.of(FluidStorage.SIDED, FluidBridge::fromFabric, FluidBridge::toFabric);
        public static final ItemCapability<ResourceHandler<FluidResource>, ItemAccess> ITEM = ItemCapability.of(FluidStorage.ITEM, FluidBridge::fromFabric, FluidBridge::toFabric);

        private Fluid() {
        }
    }
}
