package rearth.oritech.client.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.client.gui.screens.MenuScreens;
import rearth.oritech.port.neo.common.extensions.IMenuTypeExtension;
import rearth.oritech.port.neo.registries.DeferredRegister;
import rearth.oritech.Oritech;
import rearth.oritech.client.ui.*;

import java.util.function.Supplier;

public class ModScreens {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Oritech.MOD_ID);

    public static final Supplier<MenuType<OritechScreenHandler>> TREE_CUTTER_SCREEN = MENUS.register("tree_cutter_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));

    public static final Supplier<MenuType<OritechScreenHandler>> ATOMIC_FORGE_SCREEN = MENUS.register("atomic_forge_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));
    public static final Supplier<MenuType<OritechScreenHandler>> TANK_SCREEN = MENUS.register("tank_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));
    public static final Supplier<MenuType<OritechScreenHandler>> EQUIPMENT_CHARGER_SCREEN = MENUS.register("equipmentcharger_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));
    public static final Supplier<MenuType<OritechScreenHandler>> FUEL_PORT_SCREEN = MENUS.register("fuel_port_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));
    public static final Supplier<MenuType<OritechScreenHandler>> AUGMENTER_INV_SCREEN = MENUS.register("augmenter_inv_screen", () -> IMenuTypeExtension.create(OritechScreenHandler::new));

    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> LASER_SCREEN = MENUS.register("laser_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> PULVERIZER_SCREEN = MENUS.register("pulverizer_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> FRAGMENT_FORGE_SCREEN = MENUS.register("fragment_forge", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> ASSEMBLER_SCREEN = MENUS.register("assembler_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> FOUNDRY_SCREEN = MENUS.register("foundry_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> INDUSTRIAL_CHILLER_SCREEN = MENUS.register("industrial_chiller_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<LimitedEnergyStorageScreenHandler>> STORAGE_SCREEN = MENUS.register("storage_screen", () -> IMenuTypeExtension.create(LimitedEnergyStorageScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> ENERGY_TRANSMISSION_POLE_SCREEN = MENUS.register("energy_transmission_pole_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> SCHRODINGERS_SAFE_SCREEN = MENUS.register("schrodingers_safe_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> POWERED_FURNACE_SCREEN = MENUS.register("powered_furnace_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> BIO_GENERATOR_SCREEN = MENUS.register("bio_generator_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> BASIC_GENERATOR_SCREEN = MENUS.register("basic_generator_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> LAVA_GENERATOR_SCREEN = MENUS.register("lava_generator_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> FUEL_GENERATOR_SCREEN = MENUS.register("fuel_generator_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<SteamEngineScreenHandler>> STEAM_ENGINE_SCREEN = MENUS.register("steam_engine_screen", () -> IMenuTypeExtension.create(SteamEngineScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> DESTROYER_SCREEN = MENUS.register("destroyer_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> PLACER_SCREEN = MENUS.register("placer_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));
    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> FERTILIZER_SCREEN = MENUS.register("fertilizer_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));

    public static final Supplier<MenuType<UpgradableOritechScreenHandler>> ADDON_SPLICER_SCREEN = MENUS.register("addon_splicer_screen", () -> IMenuTypeExtension.create(UpgradableOritechScreenHandler::new));

    public static final Supplier<MenuType<ReactorScreenHandler>> REACTOR_SCREEN = MENUS.register("reactor_screen", () -> IMenuTypeExtension.create(ReactorScreenHandler::new));
    public static final Supplier<MenuType<CatalystScreenHandler>> CATALYST_SCREEN = MENUS.register("catalyst_screen", () -> IMenuTypeExtension.create(CatalystScreenHandler::new));
    public static final Supplier<MenuType<StabilizedEnchanterScreenHandler>> STABILIZED_ENCHANTER_SCREEN = MENUS.register("stabilized_enchanter_screen", () -> IMenuTypeExtension.create(StabilizedEnchanterScreenHandler::new));
    public static final Supplier<MenuType<AcceleratorScreenHandler>> ACCELERATOR_SCREEN = MENUS.register("accelerator_screen", () -> IMenuTypeExtension.create(AcceleratorScreenHandler::new));
    public static final Supplier<MenuType<ItemFilterScreenHandler>> ITEM_FILTER_SCREEN = MENUS.register("item_filter_screen", () -> IMenuTypeExtension.create(ItemFilterScreenHandler::new));
    public static final Supplier<MenuType<CyberneticAugmentationCenterScreenHandler>> MODIFIER_SCREEN = MENUS.register("modifier_screen", () -> IMenuTypeExtension.create(CyberneticAugmentationCenterScreenHandler::new));
    public static final Supplier<MenuType<RedstoneAddonScreenHandler>> REDSTONE_ADDON_SCREEN = MENUS.register("redstone_addon_screen", () -> IMenuTypeExtension.create(RedstoneAddonScreenHandler::new));
    public static final Supplier<MenuType<RefineryScreenHandler>> REFINERY_SCREEN = MENUS.register("refinery_screen", () -> IMenuTypeExtension.create(RefineryScreenHandler::new));
    public static final Supplier<MenuType<TaintedRefineryScreenHandler>> TAINTED_REFINERY_SCREEN = MENUS.register("tainted_refinery_screen", () -> IMenuTypeExtension.create(TaintedRefineryScreenHandler::new));

    public static final Supplier<MenuType<DroneScreenHandler>> DRONE_SCREEN = MENUS.register("drone_screen", () -> IMenuTypeExtension.create(DroneScreenHandler::new));
    public static final Supplier<MenuType<CentrifugeScreenHandler>> CENTRIFUGE_SCREEN = MENUS.register("centrifuge_screen", () -> IMenuTypeExtension.create(CentrifugeScreenHandler::new));
    public static final Supplier<MenuType<InventoryProxyScreenHandler>> INVENTORY_PROXY_SCREEN = MENUS.register("inventory_proxy_screen", () -> IMenuTypeExtension.create(InventoryProxyScreenHandler::new));

    // Порт: NeoForge RegisterMenuScreensEvent -> ванильный MenuScreens.register (открыт для модов через Fabric API).
    // Вызывать один раз из клиентской инициализации (OritechClient), после регистрации MENUS.
    public static void register() {

        // explicit types are needed here somehow because otherwise the gradle build fails. No idea why.
        MenuScreens.<OritechScreenHandler, OritechMachineScreen<OritechScreenHandler>>register(TREE_CUTTER_SCREEN.get(), OritechMachineScreen::new);
        MenuScreens.register(TANK_SCREEN.get(), TankScreen::new);
        MenuScreens.<OritechScreenHandler, OritechMachineScreen<OritechScreenHandler>>register(ATOMIC_FORGE_SCREEN.get(), OritechMachineScreen::new);
        MenuScreens.register(CATALYST_SCREEN.get(), CatalystScreen::new);
        MenuScreens.register(STABILIZED_ENCHANTER_SCREEN.get(), StabilizedEnchanterScreen::new);
        MenuScreens.register(ACCELERATOR_SCREEN.get(), AcceleratorScreen::new);
        MenuScreens.<OritechScreenHandler, OritechMachineScreen<OritechScreenHandler>>register(EQUIPMENT_CHARGER_SCREEN.get(), OritechMachineScreen::new);
        MenuScreens.<OritechScreenHandler, OritechMachineScreen<OritechScreenHandler>>register(FUEL_PORT_SCREEN.get(), OritechMachineScreen::new);
        MenuScreens.<OritechScreenHandler, OritechMachineScreen<OritechScreenHandler>>register(AUGMENTER_INV_SCREEN.get(), OritechMachineScreen::new);
        MenuScreens.register(REFINERY_SCREEN.get(), RefineryScreen::new);
        MenuScreens.register(TAINTED_REFINERY_SCREEN.get(), TaintedRefineryScreen::new);

        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(PULVERIZER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(FRAGMENT_FORGE_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(ASSEMBLER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(FOUNDRY_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(INDUSTRIAL_CHILLER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(POWERED_FURNACE_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(BIO_GENERATOR_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(LAVA_GENERATOR_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(FUEL_GENERATOR_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(BASIC_GENERATOR_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.register(STORAGE_SCREEN.get(), LimitedEnergyStorageScreen::new);
        MenuScreens.register(ENERGY_TRANSMISSION_POLE_SCREEN.get(), EnergyTransmissionPoleScreen::new);
        MenuScreens.register(SCHRODINGERS_SAFE_SCREEN.get(), SchrodingersSafeScreen::new);
        MenuScreens.register(DESTROYER_SCREEN.get(), DestroyerScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(PLACER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(FERTILIZER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.<UpgradableOritechScreenHandler, UpgradableOritechScreen<UpgradableOritechScreenHandler>>register(LASER_SCREEN.get(), UpgradableOritechScreen::new);
        MenuScreens.register(CENTRIFUGE_SCREEN.get(), CentrifugeScreen::new);
        MenuScreens.register(ADDON_SPLICER_SCREEN.get(), AddonSplicerScreen::new);

        MenuScreens.register(INVENTORY_PROXY_SCREEN.get(), InventoryProxyScreen::new);
        MenuScreens.register(REACTOR_SCREEN.get(), ReactorScreen::new);
        MenuScreens.register(MODIFIER_SCREEN.get(), CyberneticAugmentationCenterScreen::new);
        MenuScreens.register(ITEM_FILTER_SCREEN.get(), ItemFilterScreen::new);
        MenuScreens.register(DRONE_SCREEN.get(), DroneScreen::new);
        MenuScreens.register(REDSTONE_ADDON_SCREEN.get(), RedstoneAddonScreen::new);
        MenuScreens.register(STEAM_ENGINE_SCREEN.get(), SteamEngineScreen::new);
    }
}
