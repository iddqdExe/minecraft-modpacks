package io.github.iddqdexe.sbscore.corerpg;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Сравниваем байткод из jar и результат работы Mixin. Ни один экран не создаётся. */
class CoreRpgScreenTest {
	private static final String SCREENS = "dev/nightbeam/corerpg/quests/client/screen/";
	private static final String SCREEN = "net/minecraft/client/gui/screens/Screen";
	private static final String DRAW = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";
	private static final String CLEAR = "java/util/List.clear";
	private static final String SUPER = SCREEN + ".extractRenderState";

	@Test
	void optionalClientConfig() throws IOException {
		var mod = FabricLoader.getInstance().getModContainer("sbs_core").orElseThrow();
		String name = "sbs_core.corerpg.mixins.json";
		var metadata = JsonParser.parseString(Files.readString(mod.findPath("fabric.mod.json").orElseThrow()))
				.getAsJsonObject();
		var declarations = metadata.getAsJsonArray("mixins").asList().stream()
				.filter(element -> element.isJsonObject()).map(element -> element.getAsJsonObject())
				.filter(config -> name.equals(config.get("config").getAsString()))
				.map(config -> config.get("environment").getAsString()).toList();
		assertEquals(List.of("client"), declarations);
		var config = JsonParser.parseString(Files.readString(mod.findPath(name).orElseThrow())).getAsJsonObject();
		assertFalse(config.get("required").getAsBoolean());
		assertEquals(CoreRpgMixinPlugin.class.getName(), config.get("plugin").getAsString());
		assertFalse(config.getAsJsonArray("client").isEmpty());
	}

	@Test
	void backgroundPrecedesWidgets() throws IOException {
		var screen = original(SCREEN);
		var calls = trace(method(screen, "extractRenderStateWithTooltipAndSubtitles", DRAW));
		assertTrue(calls.indexOf(SCREEN + ".extractBackground") >= 0);
		assertTrue(calls.indexOf(SCREEN + ".extractBackground") < calls.indexOf(SUPER));
	}

	@ParameterizedTest
	@ValueSource(strings = {"TeamScreen", "FilterEditorScreen"})
	void originalClearsNewHits(String name) throws IOException {
		var core = FabricLoader.getInstance().getModContainer("corerpg_quests").orElseThrow();
		assertEquals("1.0.2", core.getMetadata().getVersion().getFriendlyString());
		var screen = original(SCREENS + name);
		var widgets = trace(method(screen, "extractRenderState", DRAW));
		assertEquals(List.of("hits", CLEAR, SUPER), widgets.subList(0, 3));
		assertEquals(1, widgets.stream().filter(CLEAR::equals).count());
		assertFalse(trace(method(screen, "extractBackground", DRAW)).contains(CLEAR));
		var click = method(screen, "mouseClicked", "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z");
		assertTrue(trace(click).contains("hits"));
		if (name.equals("TeamScreen")) {
			checkHitPath(screen, "renderPlayers", "chip");
			checkHitPath(screen, "renderSide", "renderNoParty", "chip");
			checkHitPath(screen, "renderMembers", "renderMemberRow");
			checkHitPath(screen, "renderSide");
			checkHitPath(screen, "renderSettings");
		} else {
			checkHitPath(screen, "renderReference");
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"TeamScreen", "FilterEditorScreen"})
	void mixinMovesClearBeforeBackground(String name) throws Exception {
		String owner = SCREENS + name;
		var before = original(owner);
		// Только загрузка через Knot без статической инициализации. Читаем экспорт после трансформации.
		Class.forName(owner.replace('/', '.'), false, getClass().getClassLoader());
		var screen = new ClassNode();
		new ClassReader(Files.readAllBytes(Path.of(".mixin.out/class", owner + ".class"))).accept(screen, 0);
		var background = trace(method(screen, "extractBackground", DRAW));
		int parent = background.indexOf(SCREEN + ".extractBackground");
		assertTrue(parent > 0, background::toString);
		assertEquals(List.of("hits", CLEAR), trace(localMethod(screen, background.get(parent - 1))));
		assertEquals(trace(method(before, "extractBackground", DRAW)), background.subList(parent, background.size()));
		var widgets = trace(method(screen, "extractRenderState", DRAW));
		assertFalse(widgets.contains(CLEAR));
		assertEquals("hits", widgets.getFirst());
		assertTrue(trace(localMethod(screen, widgets.get(1))).isEmpty());
		var expected = trace(method(before, "extractRenderState", DRAW));
		assertEquals(expected.subList(2, expected.size()), widgets.subList(2, widgets.size()));
	}

	private static ClassNode original(String owner) throws IOException {
		var node = new ClassNode();
		try (var stream = CoreRpgScreenTest.class.getResourceAsStream("/" + owner + ".class")) {
			new ClassReader(stream).accept(node, 0);
		}
		return node;
	}

	private static MethodNode method(ClassNode screen, String name, String desc) {
		return screen.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc))
				.findFirst().orElseThrow(() -> new AssertionError(screen.name + "." + name + desc));
	}

	private static MethodNode localMethod(ClassNode screen, String call) {
		return screen.methods.stream().filter(m -> call.equals(screen.name + "." + m.name)).findFirst()
				.orElseThrow(() -> new AssertionError(call));
	}

	private static void checkHitPath(ClassNode screen, String... path) {
		var current = method(screen, "extractBackground", DRAW);
		for (String name : path) {
			var calls = trace(current);
			String call = screen.name + "." + name;
			assertTrue(calls.contains(call), call);
			current = localMethod(screen, call);
		}
		var calls = trace(current);
		int hit = calls.indexOf(SCREENS + "team/Hit.<init>");
		assertTrue(calls.contains("hits") && calls.indexOf("hits") < hit, calls::toString);
		assertEquals("java/util/List.add", calls.get(hit + 1));
	}

	private static List<String> trace(MethodNode method) {
		var calls = new ArrayList<String>();
		for (var instruction : method.instructions) {
			if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETFIELD && field.name.equals("hits")
					&& field.desc.equals("Ljava/util/List;")) calls.add("hits");
			if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name);
		}
		return calls;
	}
}
