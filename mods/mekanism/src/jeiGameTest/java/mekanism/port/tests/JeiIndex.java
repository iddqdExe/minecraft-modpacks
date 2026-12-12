package mekanism.port.tests;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import mekanism.api.IMekanismAccess;
import mekanism.client.recipe_viewer.recipe.BoilerRecipeViewerRecipe;
import mekanism.common.Mekanism;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

final class JeiIndex {
    static final String ALLOY = "metallurgic_infusing/alloy/infused";
    static final String INFUSER = "metallurgic_infusing";
    static final List<String> CATEGORIES = List.of(INFUSER, "purifying", "crushing", "enriching", "smelting",
            "injecting", "dissolution", "washing", "crystallizing", "separating", "chemical_infusing", "evaporating",
            "condensentrating", "decondensentrating", "chemical_conversion", "oxidizing", "compressing",
            "combining", "sawing", "reaction", "activating", "centrifuging", "nucleosynthesizing", "liquification",
            "energy_conversion", "painting", "pigment_extracting", "pigment_mixing", "boiler_casing", "sps_casing");

    private final IJeiRuntime jei;

    JeiIndex(IJeiRuntime jei) {
        this.jei = jei;
    }

    IRecipeCategory<?> category(String name) {
        var manager = jei.getRecipeManager();
        var type = manager.getRecipeType(Mekanism.rl(name)).orElseThrow(() -> new AssertionError(name));
        return manager.getRecipeCategory(type);
    }

    void checkCategories(Minecraft client) {
        var manager = jei.getRecipeManager();
        var visible = manager.createRecipeCategoryLookup().get().map(c -> c.getRecipeType().getUid())
                .filter(id -> id.getNamespace().equals("mekanism")).map(Identifier::getPath).collect(Collectors.toSet());
        require(visible.equals(Set.copyOf(CATEGORIES)), "Видимые категории " + visible);
        var synced = client.level.recipeAccess().getSynchronizedRecipes();
        int total = 0;
        var originals = new HashSet<Identifier>();
        for (String name : CATEGORIES) {
            var category = category(name);
            var type = category.getRecipeType();
            var stations = manager.createCraftingStationLookup(type).getItemStack().toList();
            var recipes = manager.createRecipeLookup(type).get().toList();
            require(!stations.isEmpty() && !recipes.isEmpty(), "Нет рецептов или машин " + name);
            total += recipes.size();
            var expected = new HashSet<Identifier>();
            String source = name.endsWith("condensentrating") ? "rotary" : name;
            for (var holder : synced.recipes()) {
                if (Mekanism.rl(source).equals(BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()))) {
                    expected.add(holder.id().identifier());
                }
            }
            for (var recipe : recipes) {
                if (recipe instanceof RecipeHolder<?> holder && expected.remove(holder.id().identifier())) {
                    require(synced.get(holder.id()) == holder, "Чужой экземпляр рецепта " + holder.id());
                    if (holder.id().identifier().getNamespace().equals("mekanism")) originals.add(holder.id().identifier());
                }
            }
            require(expected.isEmpty(), "Пропуски в " + name + " " + expected);
            checkLayouts(category);
            System.out.printf("JEI %s recipes=%d stations=%d%n", name, recipes.size(), stations.size());
        }
        // 1 968 файлов среза за вычетом 293 крафтов и 48 ванильных рецептов печей.
        require(originals.size() == 1_627, "Получено машинных рецептов " + originals.size());
        System.out.printf("JEI categories=%d layouts=%d originals=%d%n", visible.size(), total, originals.size());
    }

    private <T> void checkLayouts(IRecipeCategory<T> category) {
        var manager = jei.getRecipeManager();
        var empty = jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        manager.createRecipeLookup(category.getRecipeType()).get().forEach(recipe -> {
            var layout = manager.createRecipeLayoutDrawable(category, recipe, empty)
                    .orElseThrow(() -> new AssertionError("Нет макета " + category.getIdentifier(recipe)));
            var slots = layout.getRecipeSlotsView();
            require(slots.getSlotViews(INPUT).stream().anyMatch(slot -> !slot.isEmpty()),
                    "Нет входов " + category.getIdentifier(recipe));
            if (!category.getRecipeType().getUid().equals(Mekanism.rl("energy_conversion"))) {
                require(slots.getSlotViews(OUTPUT).stream().anyMatch(slot -> !slot.isEmpty()),
                        "Нет выходов " + category.getIdentifier(recipe));
            }
        });
    }

    void checkLine() {
        var chemicals = IMekanismAccess.INSTANCE.jeiHelper().getChemicalIngredientType();
        var oxygen = jei.getIngredientManager().getAllIngredients(chemicals).stream()
                .filter(stack -> stack.typeHolder().getRegisteredName().equals("mekanism:oxygen")).findFirst().orElseThrow();
        var filter = jei.getGuiRuntime().getIngredientFilter();
        var original = filter.getFilterText();
        try {
            filter.setFilterText(jei.getIngredientManager().getIngredientHelper(chemicals).getDisplayName(oxygen));
            require(filter.getFilteredIngredients(chemicals).stream().anyMatch(stack -> stack.typeHolder().equals(oxygen.typeHolder())),
                    "Поиск кислорода по имени");
            filter.setFilterText(Component.translatable("alias.mekanism.ethene.ethylene").getString());
            require(filter.getFilteredIngredients(chemicals).stream().anyMatch(stack -> stack.typeHolder().getRegisteredName().equals("mekanism:ethene")),
                    "Поиск этена по псевдониму");
            require(filter.getFilteredIngredients(FabricTypes.FLUID_STACK).stream().anyMatch(stack ->
                    stack.getFluidVariant().typeHolder().getRegisteredName().equals("mekanism:ethene")), "Поиск жидкости по псевдониму");
        } finally {
            filter.setFilterText(original);
        }
        var alloy = layout(INFUSER, ALLOY);
        item(alloy, INPUT, "minecraft:copper_ingot", 1);
        item(alloy, OUTPUT, "mekanism:alloy_infused", 1);
        chemical(alloy, INPUT, "redstone", 10);
        require(alloy.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.CRAFTING_STATION).stream()
                .flatMap(slot -> slot.getItemStacks()).anyMatch(s -> s.is(net.minecraft.world.item.Items.REDSTONE)), "Нет красной пыли");

        var water = layout("separating", "separator/water");
        fluid(water, INPUT, "minecraft:water", 2);
        chemical(water, OUTPUT, "hydrogen", 2);
        chemical(water, OUTPUT, "oxygen", 1);
        var evaporation = layout("evaporating", "evaporating/brine");
        fluid(evaporation, INPUT, "minecraft:water", 10);
        fluid(evaporation, OUTPUT, "mekanism:brine", 1);
        for (boolean condense : List.of(true, false)) {
            var rotary = layout(condense ? "condensentrating" : "decondensentrating", "rotary/oxygen");
            chemical(rotary, condense ? INPUT : OUTPUT, "oxygen", 1);
            fluid(rotary, condense ? OUTPUT : INPUT, "mekanism:oxygen", 1);
        }

        String iron = "processing/iron/";
        var triple = layout("purifying", iron + "clump/from_ore");
        item(triple, INPUT, "minecraft:iron_ore", 1);
        chemical(triple, INPUT, "oxygen", 200);
        item(triple, OUTPUT, "mekanism:clump_iron", 3);
        var quadruple = layout("injecting", iron + "shard/from_ore");
        item(quadruple, INPUT, "minecraft:iron_ore", 1);
        chemical(quadruple, INPUT, "hydrogen_chloride", 200);
        item(quadruple, OUTPUT, "mekanism:shard_iron", 4);
        var dissolution = layout("dissolution", iron + "slurry/dirty/from_ore");
        item(dissolution, INPUT, "minecraft:iron_ore", 1);
        chemical(dissolution, INPUT, "sulfuric_acid", 100);
        chemical(dissolution, OUTPUT, "dirty_iron", 1000);
        var washing = layout("washing", iron + "slurry/clean");
        fluid(washing, INPUT, "minecraft:water", 5);
        chemical(washing, INPUT, "dirty_iron", 1);
        chemical(washing, OUTPUT, "clean_iron", 1);
        var crystal = layout("crystallizing", iron + "crystal/from_slurry");
        chemical(crystal, INPUT, "clean_iron", 200);
        item(crystal, OUTPUT, "mekanism:crystal_iron", 1);
        item(layout("injecting", iron + "shard/from_crystal"), OUTPUT, "mekanism:shard_iron", 1);
        item(layout("purifying", iron + "clump/from_shard"), OUTPUT, "mekanism:clump_iron", 1);
        item(layout("crushing", iron + "dirty_dust/from_clump"), OUTPUT, "mekanism:dirty_dust_iron", 1);
        item(layout("enriching", iron + "dust/from_dirty_dust"), OUTPUT, "mekanism:dust_iron", 1);
        item(layout("smelting", "/mekanism_generated/" + iron + "ingot/from_dust_smelting"), OUTPUT, "minecraft:iron_ingot", 1);
        System.out.println("JEI: поиск, наполнитель, реагенты и линия ×3–×5 проверены");
    }

    IRecipeLayoutDrawable<?> layout(String name, String path) {
        return layout(category(name), Mekanism.rl(path));
    }

    void checkBoiler(int amount) {
        checkBoiler(category("boiler_casing"), amount);
    }

    private <T> void checkBoiler(IRecipeCategory<T> category, int amount) {
        var manager = jei.getRecipeManager();
        var recipes = manager.createRecipeLookup(category.getRecipeType()).get().toList();
        var coolant = recipes.stream().filter(r -> r instanceof BoilerRecipeViewerRecipe b && b.superHeatedCoolant() != null)
                .findFirst().orElseThrow(() -> new AssertionError("Нет рецепта бойлера с перегретым натрием"));
        var layout = manager.createRecipeLayoutDrawable(category, coolant, jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        chemical(layout, INPUT, "superheated_sodium", amount);
        chemical(layout, OUTPUT, "sodium", amount);
        fluid(layout, INPUT, "minecraft:water", 1);
        chemical(layout, OUTPUT, "steam", 1);
        System.out.println("JEI: бойлер с перегретым натрием × " + amount);
    }

    private <T> IRecipeLayoutDrawable<T> layout(IRecipeCategory<T> category, Identifier id) {
        var manager = jei.getRecipeManager();
        var recipe = manager.createRecipeLookup(category.getRecipeType()).get()
                .filter(r -> r instanceof RecipeHolder<?> h && id.equals(h.id().identifier())).findFirst()
                .orElseThrow(() -> new AssertionError("Нет рецепта " + id));
        return manager.createRecipeLayoutDrawable(category, recipe, jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
    }

    private void item(IRecipeLayoutDrawable<?> layout, RecipeIngredientRole role, String id, int count) {
        check(layout, role, VanillaTypes.ITEM_STACK, id, count);
    }

    private void chemical(IRecipeLayoutDrawable<?> layout, RecipeIngredientRole role, String name, int amount) {
        check(layout, role, IMekanismAccess.INSTANCE.jeiHelper().getChemicalIngredientType(), "mekanism:" + name, amount);
    }

    private void fluid(IRecipeLayoutDrawable<?> layout, RecipeIngredientRole role, String id, int amount) {
        check(layout, role, FabricTypes.FLUID_STACK, id, amount * 81L);
    }

    private <T> void check(IRecipeLayoutDrawable<?> layout, RecipeIngredientRole role, IIngredientType<T> type, String id, long amount) {
        var helper = jei.getIngredientManager().getIngredientHelper(type);
        var stack = layout.getRecipeSlotsView().getSlotViews(role).stream().flatMap(slot -> slot.getIngredients(type))
                .filter(s -> helper.getIdentifier(s).equals(Identifier.parse(id)) && helper.getAmount(s) == amount)
                .findFirst().orElseThrow(() -> new AssertionError(layout.getRecipe() + " " + role + " " + id + " × " + amount));
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(role, type, stack);
        var lookup = jei.getRecipeManager().createRecipeLookup(layout.getRecipeCategory().getRecipeType());
        require(lookup.limitFocus(List.of(focus)).get().anyMatch(layout.getRecipe()::equals),
                "Нет рецепта в поиске по " + role + " " + id);
    }

    static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
