package owmii.powah.inventory;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import owmii.powah.Powah;
import owmii.powah.lib.menu.PowahMenus;
import owmii.powah.lib.registry.Registrar;

public class Containers {
    public static final Registrar<MenuType<?>> DR = Registrar.create(BuiltInRegistries.MENU, Powah.MOD_ID);

    public static final Supplier<MenuType<EnergyCellMenu>> ENERGY_CELL = DR.register("energy_cell",
            () -> PowahMenus.create(EnergyCellMenu::create));
    public static final Supplier<MenuType<EnderCellMenu>> ENDER_CELL = DR.register("ender_cell",
            () -> PowahMenus.create(EnderCellMenu::create));
    public static final Supplier<MenuType<FurnatorMenu>> FURNATOR = DR.register("furnator",
            () -> PowahMenus.create(FurnatorMenu::create));
    public static final Supplier<MenuType<MagmatorMenu>> MAGMATOR = DR.register("magmator",
            () -> PowahMenus.create(MagmatorMenu::create));
    public static final Supplier<MenuType<PlayerTransmitterMenu>> PLAYER_TRANSMITTER = DR.register("player_transmitter",
            () -> PowahMenus.create(PlayerTransmitterMenu::create));
    public static final Supplier<MenuType<EnergyHopperMenu>> ENERGY_HOPPER = DR.register("energy_hopper",
            () -> PowahMenus.create(EnergyHopperMenu::create));
    public static final Supplier<MenuType<CableMenu>> CABLE = DR.register("cable", () -> PowahMenus.create(CableMenu::create));
    public static final Supplier<MenuType<ReactorMenu>> REACTOR = DR.register("reactor",
            () -> PowahMenus.create(ReactorMenu::create));
    public static final Supplier<MenuType<SolarMenu>> SOLAR = DR.register("solar", () -> PowahMenus.create(SolarMenu::create));
    public static final Supplier<MenuType<ThermoMenu>> THERMO = DR.register("thermo", () -> PowahMenus.create(ThermoMenu::create));
    public static final Supplier<MenuType<DischargerMenu>> DISCHARGER = DR.register("discharger",
            () -> PowahMenus.create(DischargerMenu::create));
}
