package mekanism.port;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;

import static org.junit.jupiter.api.Assertions.*;

/** Проверяем ссылки в собранных классах, не загружая классы клиента в JVM теста. */
class EventCoverageTest {
    private static final String BUS = "mekanism/port/bus/api/IEventBus";
    private final Map<String, String> parent = new HashMap<>();
    private final Set<String> subscribed = new TreeSet<>();
    private final Set<String> posted = new TreeSet<>();

    @Test
    void subscriptionsWithoutPublisherMatchReadme() throws Exception {
        try (var files = Files.walk(Path.of(System.getProperty("mekanism.test.classes")))) {
            for (var file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                inspect(new ClassReader(Files.readAllBytes(file)));
            }
        }
        assertTrue(subscribed.size() > 30 && posted.size() > 30);
        for (String name : Set.of("tick.EntityTickEvent$Post", "entity.EntityInvulnerabilityCheckEvent",
                "entity.living.LivingIncomingDamageEvent", "entity.living.LivingFallEvent", "entity.living.LivingEvent$LivingJumpEvent",
                "entity.player.PlayerEvent$BreakSpeed", "entity.player.PlayerInteractEvent$RightClickBlock")) {
            String type = "mekanism.port.neo.event." + name;
            assertTrue(subscribed.contains(type), "Потеряна подписка " + type);
            assertTrue(posted.contains(type), "Потерян источник " + type);
        }
        // IEventBus принимает также экземпляры подклассов (например, ModConfigEvent.Loading).
        for (String event : posted) {
            for (String type = event; type != null; type = parent.get(type)) subscribed.remove(type);
        }
        Set<String> expected = new TreeSet<>();
        var section = Files.readString(Path.of("README.md")).split("## Подписки без источника событий", 2)[1].split("\n## ", 2)[0];
        section.lines().filter(line -> line.startsWith("- `")).forEach(line ->
                expected.add("mekanism.port." + line.split("`")[1]));
        assertEquals(expected, subscribed);
    }

    private void inspect(ClassReader reader) throws Exception {
        if (reader.getClassName().equals(BUS) || reader.getClassName().equals("mekanism/port/fml/ModLoader")) return;
        if (reader.getSuperName() != null) {
            parent.put(reader.getClassName().replace('/', '.'), reader.getSuperName().replace('/', '.'));
        }
        var owner = new ClassNode();
        reader.accept(owner, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        for (var method : owner.methods) {
            if (method.visibleAnnotations != null && method.visibleAnnotations.stream().anyMatch(a ->
                    a.desc.equals("Lmekanism/port/bus/api/SubscribeEvent;"))) {
                subscribed.add(Type.getArgumentTypes(method.desc)[0].getClassName());
            }
            Type literal = null;
            Analyzer<BasicValue> analyzer = null;
            for (var insn : method.instructions) {
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof Type type) literal = type;
                if (!(insn instanceof MethodInsnNode call)) continue;
                if (call.owner.equals(BUS) && call.name.equals("addListener")) {
                    assertNotNull(literal, owner.name + "." + method.name);
                    subscribed.add(literal.getClassName());
                    literal = null;
                } else if (call.owner.equals(BUS) && call.name.equals("post") ||
                        call.owner.equals("mekanism/port/fml/ModLoader") && call.name.equals("postEvent")) {
                    if (analyzer == null) {
                        // Дженерик post(E) стёрт до Object. Берём тип его аргумента со стека перед вызовом.
                        analyzer = new Analyzer<>(new BasicInterpreter(Opcodes.ASM9) {
                            @Override public BasicValue newValue(Type type) {
                                if (type != null && type.getSort() == Type.OBJECT) return new BasicValue(type);
                                return super.newValue(type);
                            }
                        });
                        analyzer.analyze(owner.name, method);
                    }
                    var frame = analyzer.getFrames()[method.instructions.indexOf(insn)];
                    posted.add(frame.getStack(frame.getStackSize() - 1).getType().getClassName());
                }
            }
        }
    }
}
