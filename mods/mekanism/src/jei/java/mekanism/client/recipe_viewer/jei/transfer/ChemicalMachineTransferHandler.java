package mekanism.client.recipe_viewer.jei.transfer;

import mekanism.api.AutomationType;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.ItemStackChemicalToObjectRecipe;
import mekanism.client.recipe_viewer.jei.RecipeRegistryHelper;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.recipetransfer.PlaceMekanismRecipe;
import mekanism.common.recipe.lookup.IRecipeLookupHandler.RecipeContainers;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.inventory.MenuType;

// Как в PlaceMekanismRecipe для книги: перекладываем только предмет, если в баке уже есть реагент.
// Слоты INPUT у этих категорий идут в порядке предмет, химикат. Пакет меняет только слот 0.
public final class ChemicalMachineTransferHandler<TILE extends TileEntityMekanism, RECIPE extends ItemStackChemicalToObjectRecipe<?, ?, ?>>
      extends JeiMachineTransferHandler<MekanismTileContainer<TILE>, RECIPE> {

    public ChemicalMachineTransferHandler(IRecipeTransferHandlerHelper helper, MenuType<MekanismTileContainer<TILE>> menu,
          IRecipeViewerRecipeType<RECIPE> type) {
        super(helper, RecipeRegistryHelper.tileContainerClass(), menu, type);
    }

    @Override
    protected TransferResult transferRecipe(RecipeContainers containers, RECIPE recipe, JeiPlacementHelper helper,
          TransactionContext transaction, AutomationType automationType) {
        var inputs = containers.inputs();
        if (inputs.size() != 2 || !(inputs.getFirst() instanceof IInventorySlot slot) || !(inputs.getLast() instanceof IChemicalTank tank)) {
            return TransferResult.INTERNAL_ERROR;
        }
        if (tank.isEmpty() || !recipe.getChemicalInput().test(tank.resource().toStack(tank.amountAsInt()))) {
            return helper.missingItems(1);
        }
        return PlaceMekanismRecipe.placeRecipe(helper, recipe.getItemInput(), slot, transaction, automationType);
    }
}
