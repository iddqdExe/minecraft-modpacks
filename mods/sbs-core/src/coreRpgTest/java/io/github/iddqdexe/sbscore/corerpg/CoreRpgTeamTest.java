package io.github.iddqdexe.sbscore.corerpg;

import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CoreRpgTeamTest {
	private static final String ROOT = "dev/nightbeam/corerpg/quests/";

	@Test
	void onlyServerBranchRequiresLevelTwo() throws IOException {
		var commands = original("command/TeamCommands");
		var register = commands.methods.stream().filter(m -> m.name.equals("register")).findFirst().orElseThrow();
		var literals = new ArrayList<String>();
		var restricted = new ArrayList<String>();
		for (var insn : register.instructions) {
			if (!(insn instanceof MethodInsnNode call)) continue;
			if (call.name.equals("literal")) literals.add((String) ((LdcInsnNode) call.getPrevious()).cst);
			if (call.name.equals("requires")) restricted.add(literals.getLast());
		}
		assertEquals(List.of("team", "info", "list", "create", "invite", "accept", "decline", "join", "leave",
				"kick", "promote", "demote", "transfer", "ally", "add", "remove", "disband", "chat", "msg",
				"settings", "name", "description", "color", "free_to_join", "server", "create", "delete", "add"), literals);
		assertEquals(List.of("server"), restricted);
		var predicate = commands.methods.stream().filter(m -> m.name.startsWith("lambda$register$")
				&& m.desc.endsWith(")Z")).findFirst().orElseThrow();
		assertTrue(Arrays.stream(predicate.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode call
				&& call.owner.equals(ROOT + "util/Perms") && call.name.equals("has")
				&& call.getPrevious().getOpcode() == Opcodes.ICONST_2));
	}

	@Test
	void clientReadsOpenPartiesOnRender() throws IOException {
		var render = original("client/screen/TeamScreen").methods.stream()
				.filter(m -> m.name.equals("renderNoParty")).findFirst().orElseThrow();
		assertTrue(Arrays.stream(render.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode call
				&& call.owner.equals(ROOT + "client/ClientQuests") && call.name.equals("openParties")));
	}

	@Test
	void knotAppliesBothServerMixins() throws Exception {
		var commands = applied("command/TeamCommands");
		assertHook(commands, "register", "sbsCore$separatePartyActions");
		assertHook(commands, "info", "sbsCore$privateDetails");
		assertHook(commands, "list", "sbsCore$visibleParties");
		assertHook(commands, "lambda$static$0", "sbsCore$visibleParties");
		var server = applied("server/ServerQuests");
		assertHook(server, "onTeamUpdated", "sbsCore$markPartiesChanged");
		assertHook(server, "onTeamDeleted", "sbsCore$markPartiesChanged");
		assertHook(server, "tick", "sbsCore$refreshParties");
		assertHook(server, "sendState", "sbsCore$rememberRecipient");
	}

	private static ClassNode original(String name) throws IOException {
		var mod = FabricLoader.getInstance().getModContainer("corerpg_quests").orElseThrow();
		var node = new ClassNode();
		new ClassReader(Files.readAllBytes(mod.findPath(ROOT + name + ".class").orElseThrow())).accept(node, ClassReader.SKIP_DEBUG);
		return node;
	}

	private static ClassNode applied(String name) throws Exception {
		String path = ROOT + name;
		Class.forName(path.replace('/', '.'), false, CoreRpgTeamTest.class.getClassLoader());
		var node = new ClassNode();
		new ClassReader(Files.readAllBytes(Path.of(".mixin.out/class", path + ".class"))).accept(node, 0);
		return node;
	}

	private static void assertHook(ClassNode owner, String method, String hook) {
		var target = owner.methods.stream().filter(m -> m.name.equals(method)).findFirst().orElseThrow();
		assertTrue(Arrays.stream(target.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode call
				&& call.owner.equals(owner.name) && call.name.contains(hook)), method + " → " + hook);
	}
}
