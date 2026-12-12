package mekanism.port.testframework;

import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Supplier;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.level.ChunkEvent;
import mekanism.port.testframework.mixin.TemplateAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Описания динамических тестов собираются до размещения структуры. */
public final class DynamicTest {
    private Supplier<StructureTemplateBuilder> template;
    private Consumer<GameTestInfo> body;
    private GameTestInfo active;

    public void registerGameTestTemplate(Supplier<StructureTemplateBuilder> builder) {
        if (template != null) throw new IllegalStateException("Duplicate template");
        template = builder;
    }

    public <H extends GameTestHelper> void onGameTest(Class<H> helper, Consumer<H> test) {
        if (body != null) throw new IllegalStateException("Duplicate test");
        body = info -> {
            H instance;
            try {
                instance = helper.getConstructor(GameTestInfo.class).newInstance(info);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(helper.getName(), e);
            }
            test.accept(instance);
        };
    }

    public <E extends ChunkEvent> void listen(Class<E> type, Consumer<E> consumer) {
        NeoForge.EVENT_BUS.addListener(type, event -> {
            if (active != null && !active.isDone()) consumer.accept(event);
        });
    }

    static void install(MinecraftServer server, String id, StructureTemplate source) {
        var target = server.getStructureTemplateManager().getOrCreate(Identifier.parse(id));
        target.load(BuiltInRegistries.BLOCK, source.save(new CompoundTag()));
        // Vanilla загружает блоки с NBT последними. В testframework вся палитра упорядочена по Y, X, Z.
        // От порядка размещения зависит, успеет ли переданный предмет продвинуться в тот же тик.
        for (var palette : ((TemplateAccess) target).mekanismtests$palettes()) {
            palette.blocks().sort(Comparator.comparingInt((StructureTemplate.StructureBlockInfo b) -> b.pos().getY())
                    .thenComparingInt(b -> b.pos().getX()).thenComparingInt(b -> b.pos().getZ()));
        }
    }

    static DynamicTest prepare(MinecraftServer server, String id, Consumer<DynamicTest> setup) {
        var test = new DynamicTest();
        setup.accept(test);
        if (test.body == null) throw new IllegalStateException("No test for " + id);
        if (test.template != null) install(server, id, test.template.get().build());
        return test;
    }

    void run(GameTestInfo info) {
        active = info;
        body.accept(info);
    }
}
