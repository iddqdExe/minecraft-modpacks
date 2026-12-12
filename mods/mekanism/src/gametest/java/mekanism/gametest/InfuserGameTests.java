package mekanism.gametest;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import mekanism.api.MekanismRegistries;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.ItemStackToChemicalRecipe;
import mekanism.api.recipes.ItemStackToEnergyRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.vanilla_input.SingleItemChemicalRecipeInput;
import mekanism.common.inventory.container.TileContainerProvider;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_client.container.PacketUpdateContainer;
import mekanism.common.network.to_server.PacketGuiInteract;
import mekanism.common.network.to_server.configuration_update.PacketEjectConfiguration;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.port.neo.network.IContainerFactory;
import mekanism.port.neo.network.handling.IPayloadContext;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import static mekanism.gametest.InfuserFixture.*;

public class InfuserGameTests {
    // Фиксированный набор исходной приёмки. Полный датапак содержит и другие рецепты.
    private static final Set<String> ACCEPTANCE_RECIPES = Set.of(
            "chemical_conversion/bio/from_bio_fuel", "chemical_conversion/bio/from_bio_fuel_block",
            "chemical_conversion/carbon/from_charcoal", "chemical_conversion/carbon/from_charcoal_block",
            "chemical_conversion/carbon/from_coal", "chemical_conversion/carbon/from_coal_block",
            "chemical_conversion/carbon/from_enriched", "chemical_conversion/diamond/from_dust",
            "chemical_conversion/diamond/from_enriched", "chemical_conversion/fungi/from_mushrooms",
            "chemical_conversion/gold/from_dust", "chemical_conversion/gold/from_enriched",
            "chemical_conversion/redstone/from_block", "chemical_conversion/redstone/from_dust",
            "chemical_conversion/redstone/from_enriched", "chemical_conversion/refined_obsidian/from_dust",
            "chemical_conversion/refined_obsidian/from_enriched", "chemical_conversion/tin/from_dust",
            "chemical_conversion/tin/from_enriched", "control_circuit/basic",
            "control_circuit/infused_advanced", "control_circuit/infused_elite",
            "control_circuit/infused_ultimate", "energy_conversion/redstone",
            "energy_conversion/redstone_block", "metallurgic_infuser",
            "metallurgic_infusing/alloy/atomic", "metallurgic_infusing/alloy/infused",
            "metallurgic_infusing/alloy/reinforced", "metallurgic_infusing/blackstone_to_gilded_blackstone",
            "metallurgic_infusing/clay_to_slime_ball", "metallurgic_infusing/clay_to_slime_block",
            "metallurgic_infusing/crimson_nylium_to_warped_nylium", "metallurgic_infusing/dirt_to_mycelium",
            "metallurgic_infusing/dirt_to_podzol", "metallurgic_infusing/mossy/cobblestone",
            "metallurgic_infusing/mossy/cobblestone_slab", "metallurgic_infusing/mossy/cobblestone_stairs",
            "metallurgic_infusing/mossy/cobblestone_wall", "metallurgic_infusing/mossy/stone_brick",
            "metallurgic_infusing/mossy/stone_brick_slab", "metallurgic_infusing/mossy/stone_brick_stairs",
            "metallurgic_infusing/mossy/stone_brick_wall", "metallurgic_infusing/netherrack_to_crimson_nylium",
            "metallurgic_infusing/sand_to_dirt", "processing/bronze/dust/from_infusing",
            "processing/bronze/ingot/from_dust_blasting", "processing/bronze/ingot/from_dust_smelting",
            "processing/bronze/ingot/from_infusing", "processing/iron/enriched",
            "processing/iron/enriched_dust", "processing/netherite/scrap_to_dust",
            "processing/refined_obsidian/dust/from_obsidian_dust", "processing/steel/enriched_iron_to_dust",
            "processing/steel/ingot/from_dust_blasting", "processing/steel/ingot/from_dust_smelting");

    private static RecipeHolder<?> infusing(ServerLevel level, ItemStack item, ChemicalStack chemical) {
        return MekanismRecipeType.getRecipeFor(MekanismRecipeType.METALLURGIC_INFUSING.get(),
                new SingleItemChemicalRecipeInput(item, chemical), level).orElse(null);
    }

    private static ItemStack matchingItem(GameTestHelper test, ItemStackIngredient ingredient, ResourceKey<?> id) {
        var sized = ingredient.ingredient();
        var item = sized.ingredient().items().findFirst()
                .orElseThrow(() -> test.assertionException("Пустой предметный тег " + id));
        return new ItemStack(item, sized.count());
    }

    @GameTest
    public void registriesRecipesAndNetworkCodecs(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var chemicals = registries.lookupOrThrow(MekanismRegistries.Keys.CHEMICAL);
        test.assertValueEqual(65, chemicals.size(), "Число химикатов из исходного датапака");
        test.assertTrue(chemicals.containsKey(id("empty")), "Нет пустого химиката");
        test.assertFalse(chemicals.containsKey(id("unknown")), "Неизвестный ID разрешился");
        var redstone = chemical(test, "redstone");
        var carbon = chemical(test, "carbon");
        var copper = new ItemStack(Items.COPPER_INGOT);
        var found = infusing(level, copper, redstone.toStack(10));
        test.assertTrue(found != null, "Рецепт по тегам меди и редстоуна не найден");
        test.assertValueEqual(id("metallurgic_infusing/alloy/infused"), found.id().identifier(), "ID сплава");
        test.assertTrue(infusing(level, copper, redstone.toStack(9)) == null, "Не хватает единицы редстоуна");
        test.assertTrue(infusing(level, copper, carbon.toStack(10)) == null, "Углерод подошёл вместо редстоуна");
        test.assertTrue(infusing(level, new ItemStack(Items.STICK), redstone.toStack(10)) == null, "Палка принята вместо меди");

        for (String id : new String[] {"metallurgic_infuser", "metallurgic_infusing/alloy/infused",
                "control_circuit/basic", "chemical_conversion/redstone/from_dust", "energy_conversion/redstone"}) {
            var key = ResourceKey.create(Registries.RECIPE, id(id));
            test.assertTrue(level.recipeAccess().byKey(key).isPresent(), "Отсутствует рецепт " + id);
        }
        var all = level.recipeAccess().getRecipes().stream()
                .filter(recipe -> recipe.id().identifier().getNamespace().equals("mekanism")).toList();
        var recipes = all.stream().filter(r -> ACCEPTANCE_RECIPES.contains(r.id().identifier().getPath())).toList();
        test.assertValueEqual(56, recipes.size(), "Число исходных рецептов Mekanism");
        test.assertValueEqual(24L, all.stream().filter(r -> r.value().getType() == MekanismRecipeType.CHEMICAL_CONVERSION.get()).count(),
                "Все преобразования химикатов в полном датапаке");
        for (var recipe : all) {
            if (!ACCEPTANCE_RECIPES.contains(recipe.id().identifier().getPath())
                    && recipe.value().getType() != MekanismRecipeType.CHEMICAL_CONVERSION.get()) continue;
            var id = recipe.id();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
            try {
                RecipeHolder.STREAM_CODEC.encode(buffer, recipe);
                var decoded = RecipeHolder.STREAM_CODEC.decode(buffer);
                test.assertValueEqual(id, decoded.id(), "Потерян ключ " + id);
                test.assertTrue(recipe.value().getSerializer() == decoded.value().getSerializer(), "Тип рецепта " + id);
                test.assertFalse(buffer.isReadable(), "Лишние байты в рецепте " + id);
                if (recipe.value() instanceof ItemStackChemicalToItemStackRecipe<?, ?> original) {
                    var copy = (ItemStackChemicalToItemStackRecipe<?, ?>) decoded.value();
                    var item = matchingItem(test, original.getItemInput(), id);
                    var chemicalInput = original.getChemicalInput();
                    var elements = chemicalInput.ingredient().chemicals();
                    test.assertTrue(!elements.isEmpty(), "Пустой химический тег " + id);
                    var reagent = ChemicalResource.of(elements.getFirst()).toStack(chemicalInput.amount());
                    var input = new SingleItemChemicalRecipeInput(item, reagent);
                    test.assertTrue(original.matches(input, level), "Рецепт отверг свой ингредиент " + id);
                    test.assertTrue(copy.matches(input, level), "Сетевой кодек потерял ингредиент " + id);
                    test.assertTrue(ItemStack.matches(original.assemble(input), copy.assemble(input)), "Искажение выхода " + id);
                } else if (recipe.value() instanceof ItemStackToChemicalRecipe<?, ?> original) {
                    var copy = (ItemStackToChemicalRecipe<?, ?>) decoded.value();
                    var item = matchingItem(test, original.getInput(), id);
                    var input = new SingleRecipeInput(item);
                    test.assertTrue(original.matches(input, level), "Рецепт отверг свой ингредиент " + id);
                    test.assertTrue(copy.matches(input, level), "Сетевой кодек потерял ингредиент " + id);
                    test.assertValueEqual(original.getOutput(item), copy.getOutput(item), "Химический выход " + id);
                } else if (recipe.value() instanceof ItemStackToEnergyRecipe original) {
                    var copy = (ItemStackToEnergyRecipe) decoded.value();
                    var item = matchingItem(test, original.getInput(), id);
                    var input = new SingleRecipeInput(item);
                    test.assertTrue(original.matches(input, level), "Рецепт отверг свой ингредиент " + id);
                    test.assertTrue(copy.matches(input, level), "Сетевой кодек потерял ингредиент " + id);
                    test.assertValueEqual(original.getOutput(item), copy.getOutput(item), "Выход энергии " + id);
                }
            } finally {
                buffer.release();
            }
        }
        test.assertValueEqual(30L, recipes.stream().filter(r -> r.value().getType() == MekanismRecipeType.METALLURGIC_INFUSING.get()).count(),
                "Число рецептов инфузора");
        test.assertValueEqual(19L, recipes.stream().filter(r -> r.value().getType() == MekanismRecipeType.CHEMICAL_CONVERSION.get()).count(),
                "Число рецептов преобразования химикатов");
        test.assertValueEqual(2L, recipes.stream().filter(r -> r.value().getType() == MekanismRecipeType.ENERGY_CONVERSION.get()).count(),
                "Число рецептов преобразования энергии");
        test.succeed();
    }

    @GameTest
    public void craftingInfuserUsesOsmiumAndVanillaFurnaces(GameTestHelper test) {
        var grid = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.FURNACE), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.REDSTONE), new ItemStack(item("ingot_osmium")), new ItemStack(Items.REDSTONE),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.FURNACE), new ItemStack(Items.IRON_INGOT)));
        var found = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, test.getLevel());
        test.assertTrue(found.isPresent(), "Раскладка инфузора не работает в верстаке");
        var result = found.orElseThrow().value().assemble(grid);
        test.assertTrue(ItemStack.matches(new ItemStack(INFUSER), result), "Неверный результат крафта");
        test.succeed();
    }

    @GameTest(maxTicks = 300)
    public void copperPausesWithoutEnergyAndFinishesExactlyOnce(GameTestHelper test) {
        var be = place(test);
        prepareAlloy(test);
        test.startSequence()
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(10, chemicalAmount(be), "Выход из одной пыли редстоуна");
                    test.assertValueEqual(0, progress(be), "Старт без питания");
                    charge(test, 400);
                })
                .thenWaitUntil(() -> test.assertValueEqual(80, progress(be), "Первый участок 400 FE / 5 FE за тик"))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(0L, energy(be), "Баланс после первого участка");
                    test.assertValueEqual(80, progress(be), "Прогресс при остановке");
                    test.assertValueEqual(10, chemicalAmount(be), "Преждевременное списание химиката");
                    test.assertTrue(getItem(be, OUTPUT).isEmpty(), "Сплав получен раньше времени");
                    charge(test, 600);
                })
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenExecute(() -> test.assertValueEqual(0L, energy(be), "Затраты на одну операцию"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void testDatapackUsesOneUnitPerRunningTick(GameTestHelper test) {
        var be = place(test);
        insert(test, Direction.UP, Items.STONE, 1);
        insert(test, Direction.DOWN, Items.REDSTONE, 10);
        charge(test, CAPACITY);
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(100, progress(be), "Расход первой порции реагента"))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(100, progress(be), "Машина продолжила работу без реагента");
                    test.assertValueEqual(0, chemicalAmount(be), "Расход на первых 100 тиках");
                    test.assertValueEqual(500L, energy(be), "Энергия ушла впустую во время паузы");
                    test.assertTrue(getItem(be, OUTPUT).isEmpty(), "Результат выдан после половины операции");
                    insert(test, Direction.DOWN, Items.REDSTONE, 10);
                })
                .thenWaitUntil(() -> test.assertTrue(getItem(be, OUTPUT).getItem() == Items.DYED_TERRACOTTA.red(),
                        "Рецепт из тестового датапака не завершён"))
                .thenExecute(() -> {
                    test.assertValueEqual(0, chemicalAmount(be), "Итоговый расход химиката");
                    test.assertValueEqual(0L, energy(be), "Итоговый расход энергии");
                    test.assertTrue(getItem(be, INPUT).isEmpty() && getItem(be, EXTRA).isEmpty(), "Лишний вход");
                })
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void bronzeRequiresThreeCopperAndReturnsFourIngots(GameTestHelper test) {
        var be = place(test);
        insert(test, Direction.DOWN, item("dust_tin"), 1);
        insert(test, Direction.UP, Items.COPPER_INGOT, 2);
        charge(test, CAPACITY);
        test.startSequence()
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(0, progress(be), "Недостаточно двух слитков для бронзы");
                    test.assertValueEqual(CAPACITY, energy(be), "Расход при неполной порции");
                    test.assertValueEqual(10, chemicalAmount(be), "Преобразование пыли олова");
                    insert(test, Direction.UP, Items.COPPER_INGOT, 1);
                })
                .thenWaitUntil(() -> test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_bronze"), 4),
                        getItem(be, OUTPUT)), "Из трёх слитков меди и пыли олова нужно четыре слитка бронзы"))
                .thenExecute(() -> {
                    test.assertTrue(getItem(be, INPUT).isEmpty(), "После операции осталась медь");
                    test.assertValueEqual(0, chemicalAmount(be), "После операции осталось олово");
                })
                .thenSucceed();
    }

    @GameTest(maxTicks = 320)
    public void removingOneCopperResetsBronzeProgress(GameTestHelper test) {
        var be = place(test);
        insert(test, Direction.DOWN, item("dust_tin"), 1);
        insert(test, Direction.UP, Items.COPPER_INGOT, 3);
        charge(test, CAPACITY);
        long spent = 60 * COST_PER_TICK;
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(60, progress(be), "Не началась обработка трёх слитков"))
                .thenExecute(() -> {
                    test.assertValueEqual(CAPACITY - spent, energy(be), "Затраты за 60 тиков");
                    var taken = removeItem(be, INPUT, 1);
                    test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), taken), "Изъят ровно один слиток");
                })
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(0, progress(be), "Сохранён прогресс после изъятия части входа");
                    test.assertValueEqual(CAPACITY - spent, energy(be), "Возврат или расход энергии после остановки");
                    test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT, 2), getItem(be, INPUT)),
                            "После изъятия должно остаться два слитка");
                    test.assertValueEqual(10, chemicalAmount(be), "Потеря олова при сбросе операции");
                    test.assertTrue(getItem(be, OUTPUT).isEmpty(), "Бронза получена из неполной порции");
                    insert(test, Direction.UP, Items.COPPER_INGOT, 1);
                    charge(test, spent);
                })
                .thenWaitUntil(() -> test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_bronze"), 4),
                        getItem(be, OUTPUT)), "После пополнения не получена полная порция бронзы"))
                .thenExecute(() -> {
                    test.assertValueEqual(0L, energy(be), "Повторная операция должна стоить полные 1 000 FE");
                    test.assertTrue(getItem(be, INPUT).isEmpty(), "После повторной операции осталась медь");
                    test.assertValueEqual(0, chemicalAmount(be), "После повторной операции осталось олово");
                })
                .thenSucceed();
    }

    @GameTest(maxTicks = 500)
    public void steelPassesThroughEnrichedIron(GameTestHelper test) {
        place(test);
        insert(test, Direction.DOWN, Items.COAL, 1);
        insert(test, Direction.UP, Items.IRON_INGOT, 1);
        charge(test, CAPACITY);
        test.startSequence()
                .thenWaitUntil(() -> checkOutput(test, "enriched_iron"))
                .thenExecute(() -> {
                    try (var tx = Transaction.openOuter()) {
                        var enriched = ItemVariant.of(item("enriched_iron"));
                        test.assertValueEqual(1L, items(test, Direction.WEST).extract(enriched, 1, tx),
                                "Не выдано обогащённое железо");
                        test.assertValueEqual(1L, items(test, Direction.UP).insert(enriched, 1, tx),
                                "Не принято обогащённое железо");
                        tx.commit();
                    }
                    insert(test, Direction.DOWN, Items.COAL, 1);
                    charge(test, CAPACITY);
                })
                .thenWaitUntil(() -> checkOutput(test, "dust_steel"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void osmiumResumesFromSavedBlockEntity(GameTestHelper test) {
        var original = place(test);
        String mode = System.getProperty("mekanism.test.checkpoint", "");
        var sequence = test.startSequence();
        if (mode.equals("resume")) {
            // Вторая JVM начинает с пустого блока и читает только файл первой JVM.
            sequence.thenExecute(() -> restoreOsmium(test, readCheckpoint(test)));
        } else {
            test.assertTrue(mode.isEmpty() || mode.equals("save"), "Неизвестный режим checkpoint " + mode);
            insert(test, Direction.DOWN, Items.REDSTONE, 2);
            insert(test, Direction.UP, item("ingot_osmium"), 1);
            charge(test, CAPACITY);
            setSide(original, TransmissionType.ENERGY, RelativeSide.FRONT, DataType.NONE); // отключить питание на лицевой стороне
            sequence.thenWaitUntil(() -> test.assertValueEqual(100, progress(original), "Не пройдена половина операции"))
                    .thenExecute(() -> {
                        test.assertValueEqual(20, chemicalAmount(original), "Две пыли редстоуна");
                        test.assertValueEqual(500L, energy(original), "Остаток энергии до сохранения");
                        var saved = original.saveWithFullMetadata(test.getLevel().registryAccess());
                        if (mode.equals("save")) writeCheckpoint(test, saved);
                        restoreOsmium(test, saved);
                    });
        }
        sequence.thenWaitUntil(() -> checkOutput(test, "basic_control_circuit"))
                .thenExecute(() -> test.assertValueEqual(0L, energy(machine(test)), "Повторное списание энергии"))
                .thenSucceed();
    }

    private static Path checkpointPath(GameTestHelper test) {
        test.assertTrue(Path.of("").toAbsolutePath().normalize().endsWith(Path.of("build", "gametest", "server")),
                "Для checkpoint нужен изолированный каталог build/gametest/server");
        return Path.of("checkpoints", "infuser.nbt");
    }

    private static void writeCheckpoint(GameTestHelper test, CompoundTag saved) {
        Path file = checkpointPath(test);
        try {
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(saved, file);
        } catch (IOException e) {
            throw test.assertionException("Не удалось записать " + file + " (" + e + ")");
        }
    }

    private static CompoundTag readCheckpoint(GameTestHelper test) {
        Path file = checkpointPath(test);
        test.assertTrue(Files.isRegularFile(file), "Нет " + file + ", сначала выполните runGameTest -Pcheckpoint=save");
        try {
            return NbtIo.readCompressed(file, NbtAccounter.defaultQuota());
        } catch (IOException | RuntimeException e) {
            throw test.assertionException("Не удалось прочитать " + file + " (" + e + ")");
        }
    }

    private static void restoreOsmium(GameTestHelper test, CompoundTag saved) {
        var level = test.getLevel();
        var pos = test.absolutePos(POS);
        var original = machine(test);
        var loaded = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess());
        test.assertTrue(loaded != null && loaded != original, "Не создан новый экземпляр из NBT");
        level.removeBlockEntity(pos);
        level.setBlockEntity(loaded);
        var restored = machine(test);
        test.assertTrue(restored == loaded, "В мире остался старый экземпляр");
        test.assertValueEqual(100, progress(restored), "Потерян прогресс");
        test.assertValueEqual(500L, energy(restored), "Потеря энергии");
        test.assertValueEqual(20, chemicalAmount(restored), "Потеря редстоуна");
        test.assertValueEqual(DataType.NONE, side(restored, TransmissionType.ENERGY, RelativeSide.FRONT), "Сброшены настройки стороны");
        test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_osmium")), getItem(restored, INPUT)),
                "Потерян слиток осмия");
        test.assertTrue(getItem(restored, OUTPUT).isEmpty() && getItem(restored, EXTRA).isEmpty(),
                "Неожиданные предметы после загрузки на середине операции");
    }

    @GameTest(maxTicks = 300)
    public void fullOutputBlocksConsumptionUntilExtraction(GameTestHelper test) {
        var be = place(test);
        var alloy = item("alloy_infused");
        setItem(be, OUTPUT, new ItemStack(alloy, 64));
        prepareAlloy(test);
        charge(test, CAPACITY);
        test.startSequence()
                .thenExecuteAfter(15, () -> {
                    test.assertValueEqual(0, progress(be), "Старт при полном выходе");
                    test.assertValueEqual(CAPACITY, energy(be), "Списание энергии при полном выходе");
                    test.assertValueEqual(10, chemicalAmount(be), "Списание химиката при полном выходе");
                    test.assertValueEqual(1, getItem(be, INPUT).getCount(), "Списание меди при полном выходе");
                    try (var tx = Transaction.openOuter()) {
                        test.assertValueEqual(64L, items(test, Direction.WEST).extract(ItemVariant.of(alloy), 64, tx),
                                "Не удалось освободить выход");
                        tx.commit();
                    }
                })
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenSucceed();
    }

    @GameTest
    public void lootRestoresComponentsAndNeverSpillsDuplicateContents(GameTestHelper test) {
        var be = place(test);
        prepareAlloy(test);
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(10, chemicalAmount(be), "Загрузка реагента"))
                .thenExecute(() -> {
                    charge(test, 321);
                    setItem(be, EXTRA, new ItemStack(Items.REDSTONE, 2));
                    setItem(be, OUTPUT, new ItemStack(item("alloy_infused"), 3));
                    setItem(be, POWER, new ItemStack(Items.REDSTONE, 4));
                    setSide(be, TransmissionType.ITEM, RelativeSide.FRONT, DataType.OUTPUT);
                    setSide(be, TransmissionType.ENERGY, RelativeSide.FRONT, DataType.NONE);
                    setSide(be, TransmissionType.CHEMICAL, RelativeSide.FRONT, DataType.OUTPUT);
                    setEjecting(be, true);
                    setControl(be, RedstoneControl.HIGH);
                    var inventory = List.of(getItem(be, EXTRA).copy(), getItem(be, INPUT).copy(),
                            getItem(be, OUTPUT).copy(), getItem(be, POWER).copy());
                    var level = test.getLevel();
                    var pos = test.absolutePos(POS);
                    var drops = Block.getDrops(level.getBlockState(pos), level, pos, be);
                    test.assertValueEqual(1, drops.size(), "Ожидается только корпус с содержимым");
                    var drop = drops.getFirst();
                    test.assertTrue(drop.getItem() == INFUSER.asItem() && drop.getCount() == 1, "Неверный дроп");
                    var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                    var encoded = ItemStack.CODEC.encodeStart(ops, drop).getOrThrow();
                    test.setBlock(POS, Blocks.AIR);
                    test.assertEntityNotPresent(EntityTypes.ITEM);
                    // При размещении BlockItem компоненты применяются однократно из фактического дропа.
                    var restored = place(test, ItemStack.CODEC.parse(ops, encoded).getOrThrow());
                    for (int i = 0; i < inventory.size(); i++) {
                        test.assertTrue(ItemStack.matches(inventory.get(i), getItem(restored, i)), "Содержимое слота " + i);
                    }
                    test.assertValueEqual(321L, energy(restored), "Перенос заряда в предмете");
                    test.assertValueEqual(10, chemicalAmount(restored), "Перенос содержимого бака в предмете");
                    test.assertValueEqual(DataType.OUTPUT, side(restored, TransmissionType.ITEM, RelativeSide.FRONT), "Сторона предметов");
                    test.assertValueEqual(DataType.NONE, side(restored, TransmissionType.ENERGY, RelativeSide.FRONT), "Сторона энергии");
                    test.assertValueEqual(DataType.OUTPUT, side(restored, TransmissionType.CHEMICAL, RelativeSide.FRONT), "Сторона химикатов");
                    test.assertValueEqual(true, ejecting(restored), "Автовыдача");
                    test.assertValueEqual(RedstoneControl.HIGH, control(restored), "Управление сигналом");
                })
                .thenSucceed();
    }

    @GameTest
    public void oversizedEnergyConversionDoesNotConsumeRedstone(GameTestHelper test) {
        var be = place(test);
        // Пыль даёт 10 000 FE. В базовый буфер на 1 000 FE не входит вся операция.
        insert(test, Direction.SOUTH, Items.REDSTONE, 1);
        test.runAfterDelay(10, () -> {
            test.assertValueEqual(0L, energy(be), "Частичное преобразование энергии");
            test.assertTrue(ItemStack.matches(new ItemStack(Items.REDSTONE), getItem(be, POWER)), "Потеря редстоуна");
            test.assertValueEqual(0, chemicalAmount(be), "Пыль отправлена в другой слот");
            test.succeed();
        });
    }

    @GameTest
    public void serverMenuMovesItemsAndRejectsStaleActions(GameTestHelper test) {
        var be = place(test);
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(POS);
        player.setPos(Vec3.atCenterOf(pos.north()));
        var inv = player.getInventory();
        var provider = (TileContainerProvider) MekanismContainerTypes.METALLURGIC_INFUSER.getProvider(
                INFUSER.getName(), be, true);
        var menu = (MekanismTileContainer<?>) provider.createMenu(5, inv, player);
        test.assertTrue(menu != null && menu.getTileEntity() == be, "Не создалось меню нужной машины");
        var context = new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Неожиданный пакет " + payload.type()); }
            @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
        };
        var eject = new PacketEjectConfiguration(pos, TransmissionType.ITEM);
        test.assertFalse(ejecting(be), "Автоматическая выдача включена без команды");
        eject.handle(context);
        test.assertFalse(ejecting(be), "Принята команда до открытия меню");
        player.containerMenu = menu;
        var packet = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        try {
            IContainerFactory.OPENING_DATA.encode(packet, provider.getScreenOpeningData(player));
            byte[] data = IContainerFactory.OPENING_DATA.decode(packet);
            test.assertFalse(packet.isReadable(), "Лишние байты в пакете открытия");
            var buffer = Unpooled.wrappedBuffer(data);
            try {
                test.assertValueEqual(pos, TileContainerProvider.TILE_DATA.decode(buffer), "Позиция в пакете открытия");
                test.assertFalse(buffer.isReadable(), "Лишние данные в пакете инфузора");
            } finally {
                buffer.release();
            }
        } finally {
            packet.release();
        }
        test.assertTrue(menu.stillValid(player), "Меню рядом с машиной недоступно");
        inv.setItem(9, new ItemStack(Items.COPPER_INGOT));
        inv.setItem(10, new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, menu.getPlayerSlot(9).index);
        menu.quickMoveStack(player, menu.getPlayerSlot(10).index);
        test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), getItem(be, INPUT)), "Shift-клик меди");
        test.assertTrue(ItemStack.matches(new ItemStack(Items.REDSTONE), getItem(be, EXTRA)), "Shift-клик реагента");
        test.assertTrue(inv.getItem(9).isEmpty() && inv.getItem(10).isEmpty(), "После перекладки предметы удвоились");
        var output = menu.getInventoryContainerSlots().stream()
                .filter(slot -> slot.getInventorySlot() == be.getInventorySlots().get(OUTPUT)).findFirst().orElseThrow();
        test.assertFalse(output.mayPlace(new ItemStack(Items.COPPER_INGOT)), "Ручной ввод в выход");
        setItem(be, POWER, removeItem(be, EXTRA, 1));
        inv.setItem(11, new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, menu.getPlayerSlot(11).index);
        test.assertTrue(getItem(be, EXTRA).isEmpty() && getItem(be, POWER).getCount() == 2,
                "Shift-клик не дополнил существующий стек редстоуна");
        setItem(be, OUTPUT, new ItemStack(item("alloy_infused")));
        inv.setItem(12, new ItemStack(item("alloy_infused")));
        menu.quickMoveStack(player, menu.getPlayerSlot(12).index);
        test.assertValueEqual(1, getItem(be, OUTPUT).getCount(), "Shift-клик пополнил закрытый выход");
        test.assertFalse(menu.clickMenuButton(player, 21), "Принята неизвестная команда");
        test.assertFalse(ejecting(be), "Неизвестная команда изменила автовыдачу");
        test.assertTrue(PacketUtils.ejector(context, pos) != null, "Нет доступа к автовыдаче из открытого меню");
        eject.handle(context);
        test.assertTrue(ejecting(be), "Автоматическая выдача осталась выключена");
        var redstone = chemical(test, "redstone");
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(10L, chemicals(test, Direction.UP).insert(redstone, 10, tx), "Приём реагента");
            tx.commit();
        }
        var filled = syncPacket(test, menu);
        new PacketGuiInteract(PacketGuiInteract.GuiInteraction.DUMP_BUTTON, pos).handle(context);
        test.assertTrue(be.infusionTank.resource().isEmpty(), "Не сработала кнопка сброса");
        var empty = syncPacket(test, menu);
        // Проигрываем оба состояния тем же обработчиком, который применяет их на клиенте.
        filled.handle(context);
        test.assertValueEqual(redstone.toStack(10), be.infusionTank.resource().toStack(chemicalAmount(be)), "Тип и объём реагента в меню");
        empty.handle(context);
        test.assertTrue(be.infusionTank.resource().isEmpty() && chemicalAmount(be) == 0, "После сброса меню показывает непустой бак");
        player.setPos(Vec3.atCenterOf(pos.north(40)));
        eject.handle(context);
        test.assertTrue(ejecting(be), "Принята команда издалека");
        test.assertTrue(PacketUtils.ejector(context, pos) == null, "Удалённый доступ к автовыдаче");
        player.setPos(Vec3.atCenterOf(pos.north()));
        test.setBlock(POS, Blocks.AIR);
        var replacement = place(test);
        test.assertFalse(menu.stillValid(player), "Старое меню привязалось к заменённой машине");
        eject.handle(context);
        test.assertFalse(ejecting(replacement), "Принята команда для старого экземпляра");
        test.assertTrue(PacketUtils.blockEntity(context, pos) == null, "Старое меню получило новую машину");
        test.succeed();
    }

    private static PacketUpdateContainer syncPacket(GameTestHelper test, MekanismTileContainer<?> menu) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
        try {
            PacketUpdateContainer.STREAM_CODEC.encode(buffer, menu.initialSyncPacket());
            var decoded = PacketUpdateContainer.STREAM_CODEC.decode(buffer);
            test.assertValueEqual((short) menu.containerId, decoded.windowId(), "Номер окна в пакете");
            test.assertFalse(decoded.data().isEmpty(), "В меню нет синхронизируемых параметров");
            test.assertFalse(buffer.isReadable(), "Лишние байты в пакете синхронизации");
            return decoded;
        } finally {
            buffer.release();
        }
    }
}
