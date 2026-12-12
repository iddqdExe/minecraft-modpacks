package mekanism.gametest;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mekanism.Mekanism;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import mekanism.menu.InfuserMenu;
import mekanism.recipe.ChemicalConversion;
import mekanism.recipe.EnergyConversion;
import mekanism.recipe.InfusingRecipe;
import mekanism.recipe.MekInput;
import mekanism.recipe.MekRecipe;
import mekanism.recipe.MekRecipes;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import static mekanism.gametest.InfuserFixture.*;

public class InfuserGameTests {
    @GameTest
    public void registriesRecipesAndNetworkCodecs(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var chemicals = registries.lookupOrThrow(Chemical.KEY);
        test.assertValueEqual(65, chemicals.size(), "Число химикатов из исходного датапака");
        test.assertTrue(chemicals.containsKey(Mekanism.id("empty")), "Нет пустого химиката");
        test.assertFalse(chemicals.containsKey(Mekanism.id("unknown")), "Неизвестный ID разрешился");
        var redstone = ChemicalResource.of(registries, Mekanism.id("redstone"));
        var carbon = ChemicalResource.of(registries, Mekanism.id("carbon"));
        var copper = new ItemStack(Items.COPPER_INGOT);
        var found = MekRecipes.infusing(level, copper, redstone.toStack(10));
        test.assertTrue(found != null, "Рецепт по тегам меди и редстоуна не найден");
        test.assertValueEqual(Mekanism.id("metallurgic_infusing/alloy/infused"), found.id().identifier(), "ID сплава");
        test.assertTrue(MekRecipes.infusing(level, copper, redstone.toStack(9)) == null, "Не хватает единицы редстоуна");
        test.assertTrue(MekRecipes.infusing(level, copper, carbon.toStack(10)) == null, "Углерод подошёл вместо редстоуна");
        test.assertTrue(MekRecipes.infusing(level, new ItemStack(Items.STICK), redstone.toStack(10)) == null, "Палка принята вместо меди");

        for (String id : new String[] {"metallurgic_infuser", "metallurgic_infusing/alloy/infused",
                "control_circuit/basic", "chemical_conversion/redstone/from_dust", "energy_conversion/redstone"}) {
            var key = ResourceKey.create(Registries.RECIPE, Mekanism.id(id));
            test.assertTrue(level.recipeAccess().byKey(key).isPresent(), "Отсутствует рецепт " + id);
        }
        var recipes = level.recipeAccess().getRecipes().stream()
                .filter(recipe -> recipe.id().identifier().getNamespace().equals("mekanism")).toList();
        test.assertValueEqual(56, recipes.size(), "Число загруженных рецептов Mekanism");
        for (var recipe : recipes) {
            var id = recipe.id();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
            try {
                RecipeHolder.STREAM_CODEC.encode(buffer, recipe);
                var decoded = RecipeHolder.STREAM_CODEC.decode(buffer);
                test.assertValueEqual(id, decoded.id(), "Потерян ключ " + id);
                test.assertTrue(recipe.value().getSerializer() == decoded.value().getSerializer(), "Тип рецепта " + id);
                test.assertFalse(buffer.isReadable(), "Лишние байты в рецепте " + id);
                if (recipe.value() instanceof MekRecipe original && decoded.value() instanceof MekRecipe copy) {
                    var item = original.input().ingredient().items().findFirst()
                            .orElseThrow(() -> test.assertionException("Пустой предметный тег " + id));
                    var chemical = ChemicalStack.EMPTY;
                    if (original instanceof InfusingRecipe infusing) {
                        var elements = infusing.chemicalInput().ingredient();
                        test.assertTrue(elements.size() > 0, "Пустой химический тег " + id);
                        chemical = ChemicalResource.of(elements.get(0)).toStack(infusing.chemicalAmount());
                    }
                    var input = new MekInput(new ItemStack(item, original.itemCount()), chemical);
                    test.assertTrue(original.matches(input, level), "Рецепт отверг свой ингредиент " + id);
                    test.assertTrue(copy.matches(input, level), "Сетевой кодек потерял ингредиент " + id);
                    if (original instanceof ChemicalConversion chemicalRecipe) {
                        test.assertValueEqual(chemicalRecipe.output(), ((ChemicalConversion) copy).output(), "Химический выход " + id);
                    } else if (original instanceof EnergyConversion energyRecipe) {
                        test.assertValueEqual(energyRecipe.output(), ((EnergyConversion) copy).output(), "Выход энергии " + id);
                    } else {
                        test.assertTrue(ItemStack.matches(original.assemble(input), copy.assemble(input)), "Искажение выхода " + id);
                    }
                }
            } finally {
                buffer.release();
            }
        }
        test.assertValueEqual(30L, recipes.stream().filter(r -> r.value().getType() == MekRecipes.INFUSING).count(),
                "Число рецептов инфузора");
        test.assertValueEqual(19L, recipes.stream().filter(r -> r.value().getType() == MekRecipes.CHEMICAL_CONVERSION).count(),
                "Число рецептов преобразования химикатов");
        test.assertValueEqual(2L, recipes.stream().filter(r -> r.value().getType() == MekRecipes.ENERGY_CONVERSION).count(),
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
        test.assertTrue(ItemStack.matches(new ItemStack(Mekanism.INFUSER), result), "Неверный результат крафта");
        test.succeed();
    }

    @GameTest(maxTicks = 300)
    public void copperPausesWithoutEnergyAndFinishesExactlyOnce(GameTestHelper test) {
        var be = place(test);
        prepareAlloy(test);
        test.startSequence()
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(10, be.chemicalAmount(), "Выход из одной пыли редстоуна");
                    test.assertValueEqual(0, be.progress(), "Старт без питания");
                    charge(test, 400);
                })
                .thenWaitUntil(() -> test.assertValueEqual(80, be.progress(), "Первый участок 400 FE / 5 FE за тик"))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(0L, be.energy(), "Баланс после первого участка");
                    test.assertValueEqual(80, be.progress(), "Прогресс при остановке");
                    test.assertValueEqual(10, be.chemicalAmount(), "Преждевременное списание химиката");
                    test.assertTrue(be.getItem(OUTPUT).isEmpty(), "Сплав получен раньше времени");
                    charge(test, 600);
                })
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenExecute(() -> test.assertValueEqual(0L, be.energy(), "Затраты на одну операцию"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void testDatapackUsesOneUnitPerRunningTick(GameTestHelper test) {
        var be = place(test);
        insert(test, Direction.UP, Items.STONE, 1);
        insert(test, Direction.DOWN, Items.REDSTONE, 10);
        charge(test, CAPACITY);
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(100, be.progress(), "Расход первой порции реагента"))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(100, be.progress(), "Машина продолжила работу без реагента");
                    test.assertValueEqual(0, be.chemicalAmount(), "Расход на первых 100 тиках");
                    test.assertValueEqual(500L, be.energy(), "Энергия ушла впустую во время паузы");
                    test.assertTrue(be.getItem(OUTPUT).isEmpty(), "Результат выдан после половины операции");
                    insert(test, Direction.DOWN, Items.REDSTONE, 10);
                })
                .thenWaitUntil(() -> test.assertTrue(be.getItem(OUTPUT).getItem() == Items.DYED_TERRACOTTA.red(),
                        "Рецепт из тестового датапака не завершён"))
                .thenExecute(() -> {
                    test.assertValueEqual(0, be.chemicalAmount(), "Итоговый расход химиката");
                    test.assertValueEqual(0L, be.energy(), "Итоговый расход энергии");
                    test.assertTrue(be.getItem(INPUT).isEmpty() && be.getItem(EXTRA).isEmpty(), "Лишний вход");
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
                    test.assertValueEqual(0, be.progress(), "Недостаточно двух слитков для бронзы");
                    test.assertValueEqual(CAPACITY, be.energy(), "Расход при неполной порции");
                    test.assertValueEqual(10, be.chemicalAmount(), "Преобразование пыли олова");
                    insert(test, Direction.UP, Items.COPPER_INGOT, 1);
                })
                .thenWaitUntil(() -> test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_bronze"), 4),
                        be.getItem(OUTPUT)), "Из трёх слитков меди и пыли олова нужно четыре слитка бронзы"))
                .thenExecute(() -> {
                    test.assertTrue(be.getItem(INPUT).isEmpty(), "После операции осталась медь");
                    test.assertValueEqual(0, be.chemicalAmount(), "После операции осталось олово");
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
                .thenWaitUntil(() -> test.assertValueEqual(60, be.progress(), "Не началась обработка трёх слитков"))
                .thenExecute(() -> {
                    test.assertValueEqual(CAPACITY - spent, be.energy(), "Затраты за 60 тиков");
                    var taken = be.removeItem(INPUT, 1);
                    test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), taken), "Изъят ровно один слиток");
                })
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(0, be.progress(), "Сохранён прогресс после изъятия части входа");
                    test.assertValueEqual(CAPACITY - spent, be.energy(), "Возврат или расход энергии после остановки");
                    test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT, 2), be.getItem(INPUT)),
                            "После изъятия должно остаться два слитка");
                    test.assertValueEqual(10, be.chemicalAmount(), "Потеря олова при сбросе операции");
                    test.assertTrue(be.getItem(OUTPUT).isEmpty(), "Бронза получена из неполной порции");
                    insert(test, Direction.UP, Items.COPPER_INGOT, 1);
                    charge(test, spent);
                })
                .thenWaitUntil(() -> test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_bronze"), 4),
                        be.getItem(OUTPUT)), "После пополнения не получена полная порция бронзы"))
                .thenExecute(() -> {
                    test.assertValueEqual(0L, be.energy(), "Повторная операция должна стоить полные 1 000 FE");
                    test.assertTrue(be.getItem(INPUT).isEmpty(), "После повторной операции осталась медь");
                    test.assertValueEqual(0, be.chemicalAmount(), "После повторной операции осталось олово");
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
            original.handleButton(6); // отключить питание на лицевой стороне
            sequence.thenWaitUntil(() -> test.assertValueEqual(100, original.progress(), "Не пройдена половина операции"))
                    .thenExecute(() -> {
                        test.assertValueEqual(20, original.chemicalAmount(), "Две пыли редстоуна");
                        test.assertValueEqual(500L, original.energy(), "Остаток энергии до сохранения");
                        var saved = original.saveWithFullMetadata(test.getLevel().registryAccess());
                        if (mode.equals("save")) writeCheckpoint(test, saved);
                        restoreOsmium(test, saved);
                    });
        }
        sequence.thenWaitUntil(() -> checkOutput(test, "basic_control_circuit"))
                .thenExecute(() -> test.assertValueEqual(0L, machine(test).energy(), "Повторное списание энергии"))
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
        test.assertValueEqual(100, restored.progress(), "Потерян прогресс");
        test.assertValueEqual(500L, restored.energy(), "Потеря энергии");
        test.assertValueEqual(20, restored.chemicalAmount(), "Потеря редстоуна");
        test.assertValueEqual(0, restored.data().get(10), "Сброшены настройки стороны");
        test.assertTrue(ItemStack.matches(new ItemStack(item("ingot_osmium")), restored.getItem(INPUT)),
                "Потерян слиток осмия");
        test.assertTrue(restored.getItem(OUTPUT).isEmpty() && restored.getItem(EXTRA).isEmpty(),
                "Неожиданные предметы после загрузки на середине операции");
    }

    @GameTest(maxTicks = 300)
    public void fullOutputBlocksConsumptionUntilExtraction(GameTestHelper test) {
        var be = place(test);
        var alloy = item("alloy_infused");
        be.setItem(OUTPUT, new ItemStack(alloy, 64));
        prepareAlloy(test);
        charge(test, CAPACITY);
        test.startSequence()
                .thenExecuteAfter(15, () -> {
                    test.assertValueEqual(0, be.progress(), "Старт при полном выходе");
                    test.assertValueEqual(CAPACITY, be.energy(), "Списание энергии при полном выходе");
                    test.assertValueEqual(10, be.chemicalAmount(), "Списание химиката при полном выходе");
                    test.assertValueEqual(1, be.getItem(INPUT).getCount(), "Списание меди при полном выходе");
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
                .thenWaitUntil(() -> test.assertValueEqual(10, be.chemicalAmount(), "Загрузка реагента"))
                .thenExecute(() -> {
                    charge(test, 321);
                    be.setItem(EXTRA, new ItemStack(Items.REDSTONE, 2));
                    be.setItem(OUTPUT, new ItemStack(item("alloy_infused"), 3));
                    be.setItem(POWER, new ItemStack(Items.REDSTONE, 4));
                    be.handleButton(0);
                    be.handleButton(6);
                    be.handleButton(12);
                    be.handleButton(19);
                    be.handleButton(20);
                    var inventory = List.of(be.getItem(EXTRA).copy(), be.getItem(INPUT).copy(),
                            be.getItem(OUTPUT).copy(), be.getItem(POWER).copy());
                    var level = test.getLevel();
                    var pos = test.absolutePos(POS);
                    var drops = Block.getDrops(level.getBlockState(pos), level, pos, be);
                    test.assertValueEqual(1, drops.size(), "Ожидается только корпус с содержимым");
                    var drop = drops.getFirst();
                    test.assertTrue(drop.getItem() == Mekanism.INFUSER.asItem() && drop.getCount() == 1, "Неверный дроп");
                    var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                    var encoded = ItemStack.CODEC.encodeStart(ops, drop).getOrThrow();
                    test.setBlock(POS, Blocks.AIR);
                    test.assertEntityNotPresent(EntityTypes.ITEM);
                    var restored = place(test);
                    restored.applyComponentsFromItemStack(ItemStack.CODEC.parse(ops, encoded).getOrThrow());
                    for (int i = 0; i < inventory.size(); i++) {
                        test.assertTrue(ItemStack.matches(inventory.get(i), restored.getItem(i)), "Содержимое слота " + i);
                    }
                    test.assertValueEqual(321L, restored.energy(), "Перенос заряда в предмете");
                    test.assertValueEqual(10, restored.chemicalAmount(), "Перенос содержимого бака в предмете");
                    test.assertValueEqual(2, restored.data().get(4), "Сторона предметов");
                    test.assertValueEqual(0, restored.data().get(10), "Сторона энергии");
                    test.assertValueEqual(2, restored.data().get(16), "Сторона химикатов");
                    test.assertValueEqual(1, restored.data().get(22), "Автовыдача");
                    test.assertValueEqual(1, restored.data().get(23), "Управление сигналом");
                })
                .thenSucceed();
    }

    @GameTest
    public void oversizedEnergyConversionDoesNotConsumeRedstone(GameTestHelper test) {
        var be = place(test);
        // Пыль даёт 10 000 FE. В базовый буфер на 1 000 FE не входит вся операция.
        insert(test, Direction.SOUTH, Items.REDSTONE, 1);
        test.runAfterDelay(10, () -> {
            test.assertValueEqual(0L, be.energy(), "Частичное преобразование энергии");
            test.assertTrue(ItemStack.matches(new ItemStack(Items.REDSTONE), be.getItem(POWER)), "Потеря редстоуна");
            test.assertValueEqual(0, be.chemicalAmount(), "Пыль отправлена в другой слот");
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
        var packet = be.getScreenOpeningData(player);
        test.assertValueEqual(pos, packet.pos(), "Позиция в пакете открытия");
        var menu = (InfuserMenu) be.createMenu(5, inv, player);
        test.assertFalse(menu.clickMenuButton(player, 19), "Принята команда до открытия меню");
        player.containerMenu = menu;
        test.assertTrue(menu.stillValid(player), "Меню рядом с машиной недоступно");
        inv.setItem(9, new ItemStack(Items.COPPER_INGOT));
        inv.setItem(10, new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, 4);
        menu.quickMoveStack(player, 5);
        test.assertTrue(ItemStack.matches(new ItemStack(Items.COPPER_INGOT), be.getItem(INPUT)), "Shift-клик меди");
        test.assertTrue(ItemStack.matches(new ItemStack(Items.REDSTONE), be.getItem(EXTRA)), "Shift-клик реагента");
        test.assertTrue(inv.getItem(9).isEmpty() && inv.getItem(10).isEmpty(), "После перекладки предметы удвоились");
        test.assertFalse(menu.getSlot(OUTPUT).mayPlace(new ItemStack(Items.COPPER_INGOT)), "Ручной ввод в выход");
        be.setItem(POWER, be.removeItem(EXTRA, 1));
        inv.setItem(11, new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, 6);
        test.assertTrue(be.getItem(EXTRA).isEmpty() && be.getItem(POWER).getCount() == 2,
                "Shift-клик не дополнил существующий стек редстоуна");
        be.setItem(OUTPUT, new ItemStack(item("alloy_infused")));
        inv.setItem(12, new ItemStack(item("alloy_infused")));
        menu.quickMoveStack(player, 7);
        test.assertValueEqual(1, be.getItem(OUTPUT).getCount(), "Shift-клик пополнил закрытый выход");
        test.assertFalse(menu.clickMenuButton(player, 21), "Принята неизвестная команда");
        test.assertTrue(menu.clickMenuButton(player, 19), "Не включается автоматическая выдача");
        test.assertValueEqual(1, be.data().get(22), "Автоматическая выдача осталась выключена");
        var redstone = ChemicalResource.of(test.getLevel().registryAccess(), Mekanism.id("redstone"));
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(10L, be.chemicals(Direction.UP).insert(redstone, 10, tx), "Приём реагента");
            tx.commit();
        }
        test.assertValueEqual(redstone.toStack(10), menu.syncedTank(), "Тип и объём реагента в меню");
        test.assertTrue(menu.clickMenuButton(player, 18), "Не сработала кнопка сброса");
        test.assertTrue(menu.syncedTank().isEmpty(), "После сброса меню показывает непустой бак");
        player.setPos(Vec3.atCenterOf(pos.north(40)));
        test.assertFalse(menu.clickMenuButton(player, 19), "Принята команда издалека");
        player.setPos(Vec3.atCenterOf(pos.north()));
        test.setBlock(POS, Blocks.AIR);
        place(test);
        test.assertFalse(menu.stillValid(player), "Старое меню привязалось к заменённой машине");
        test.assertFalse(menu.clickMenuButton(player, 19), "Принята команда для старого экземпляра");
        test.succeed();
    }
}
