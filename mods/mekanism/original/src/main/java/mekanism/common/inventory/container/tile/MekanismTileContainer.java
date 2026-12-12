package mekanism.common.inventory.container.tile;

import java.util.List;
import java.util.Objects;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.common.inventory.container.IEmptyContainer;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.VirtualInventoryContainerSlot;
import mekanism.common.lib.multiblock.IMultiblock;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.lib.multiblock.Structure;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.tile.prefab.TileEntityStructuralMultiblock;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentUpgrade;
import mekanism.common.util.WorldUtils;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public class MekanismTileContainer<TILE extends TileEntityMekanism> extends MekanismContainer {

    @Nullable
    private VirtualInventoryContainerSlot upgradeSlot;
    @Nullable
    private VirtualInventoryContainerSlot upgradeOutputSlot;
    protected final TILE tile;

    // Точка доступа выбирается только сервером при активации структурного блока.
    @Nullable
    private StructuralAccess structuralAccess;

    private record StructuralAccess(TileEntityStructuralMultiblock glass, Structure structure, MultiblockData data) {
        boolean valid(Player player, TileEntityMekanism target) {
            Level level = player.level();
            return glass.getLevel() == level && !glass.isRemoved() && WorldUtils.isBlockLoaded(level, glass.getBlockPos())
                  && Container.stillValidBlockEntity(glass, player)
                  && level.getBlockEntity(target.getBlockPos()) == target
                  && structure.isValid() && structure.getController() == target && glass.hasStructure(structure)
                  && target instanceof IMultiblock<?> controller && controller.getStructure() == structure
                  && structure.getMultiblockData() == data && data.isFormed() && data.allowsStructuralGuiAccess(glass)
                  && data.getBounds().getRelativeLocation(glass.getBlockPos()).isWall()
                  && IBlockSecurityUtils.INSTANCE.canAccess(player, level, glass.getBlockPos(), glass);
        }
    }

    public static InteractionResult activateThroughGlass(Player player, InteractionHand hand, TileEntityStructuralMultiblock glass,
          Structure structure, MultiblockData data, IMultiblock<?> controller) {
        var previous = player.containerMenu;
        var level = player.level();
        if (!level.isClientSide() && (!Container.stillValidBlockEntity(glass, player)
              || !IBlockSecurityUtils.INSTANCE.canAccess(player, level, glass.getBlockPos(), glass))) {
            return InteractionResult.FAIL;
        }
        var result = controller.onActivate(level, player, hand);
        if (!level.isClientSide() && player.containerMenu != previous && player.containerMenu instanceof MekanismTileContainer<?> menu
              && menu.tile == controller) {
            menu.structuralAccess = new StructuralAccess(glass, structure, data);
        }
        return result;
    }

    // Вызывается после проверки адресата в PacketUtils. При смене вкладки старое меню закрывается.
    public static void openTab(Player player, @Nullable MenuProvider provider) {
        if (provider == null) return;
        var previous = player.containerMenu;
        player.openMenu(provider);
        if (previous instanceof MekanismTileContainer<?> from && player.containerMenu instanceof MekanismTileContainer<?> to
              && from.tile == to.tile) {
            to.structuralAccess = from.structuralAccess;
        }
    }

    public MekanismTileContainer(ContainerTypeRegistryObject<?> type, int id, Inventory inv, TILE tile) {
        this.tile = tile;
        super(type, id, inv);
        addContainerTrackers();
        addSlotsAndOpen();
    }

    protected void addContainerTrackers() {
        tile.addContainerTrackers(this);
    }

    @Override
    public TILE getTileEntity() {
        return tile;
    }

    @Override
    public boolean canPlayerAccess(Player player) {
        Level level = tile.getLevel();
        if (level == null) {
            return false;
        }
        return IBlockSecurityUtils.INSTANCE.canAccess(player, level, tile.getBlockPos(), tile);
    }

    @Override
    protected void openInventory(Inventory inv) {
        super.openInventory(inv);
        tile.open(inv.player);
    }

    @Override
    protected void closeInventory(Player player) {
        super.closeInventory(player);
        tile.close(player);
    }

    @Override
    public boolean stillValid(Player player) {
        //prevent Containers from remaining valid after the chunk has unloaded;
        if (tile.getLevel() != player.level() || !tile.hasGui() || tile.isRemoved() || !WorldUtils.isBlockLoaded(player.level(), tile.getBlockPos())) {
            return false;
        }
        return structuralAccess == null ? Container.stillValidBlockEntity(tile, player) : structuralAccess.valid(player, tile) && canPlayerAccess(player);
    }

    @Override
    protected void addSlots(Player player) {
        super.addSlots(player);
        if (this instanceof IEmptyContainer) {
            //Don't include the inventory slots
            return;
        }
        if (tile.supportsUpgrades()) {
            TileComponentUpgrade upgradeComponent = Objects.requireNonNull(tile.getComponent(), "Upgrade component should be present");
            //Add the virtual slot for the upgrade (add them before the main inventory to make sure they take priority in targeting)
            addSlot(upgradeSlot = upgradeComponent.getUpgradeSlot().createContainerSlot(player));
            addSlot(upgradeOutputSlot = upgradeComponent.getUpgradeOutputSlot().createContainerSlot(player));
        }
        if (tile.hasInventory()) {
            //Get all the inventory slots the tile has
            List<IInventorySlot> inventorySlots = tile.getInventorySlots();
            for (IInventorySlot inventorySlot : inventorySlots) {
                Slot containerSlot = inventorySlot.createContainerSlot(player);
                if (containerSlot != null) {
                    addSlot(containerSlot);
                }
            }
        }
    }

    @Nullable
    public VirtualInventoryContainerSlot getUpgradeSlot() {
        return upgradeSlot;
    }

    @Nullable
    public VirtualInventoryContainerSlot getUpgradeOutputSlot() {
        return upgradeOutputSlot;
    }

    @Nullable
    @Override
    protected Object getRecipeHandler() {
        return tile;
    }
}