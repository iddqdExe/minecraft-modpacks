package io.github.iddqdexe.sbscore.navigation;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.iddqdexe.sbscore.SbsCore;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Путевой компас The Long Road. Табло только читаем, выбор и точка остаются на предмете. */
public final class TravelCompass implements ModInitializer {
	private static final int COOLDOWN = 100;
	private static final int TIMEOUT = 400;
	private static final List<String> MODS = List.of("mekanism", "mekanismgenerators", "powah", "oritech",
			"aether_ii", "endrem", "mr_true_ending");

	private record Request(ItemStack stack, Destination target, StructureSearch search, long deadline) {}

	private final List<String> missingMods = MODS.stream().filter(id -> !FabricLoader.getInstance().isModLoaded(id)).toList();
	private final LinkedHashMap<UUID, Request> requests = new LinkedHashMap<>();
	private final Map<UUID, Long> ready = new HashMap<>();
	private final Cache<StructureSearch.Key, Optional<BlockPos>> cache = CacheBuilder.newBuilder()
			.maximumSize(512).expireAfterWrite(Duration.ofMinutes(5)).build();

	@Override
	public void onInitialize() {
		UseItemCallback.EVENT.register(this::use);
		if (!missingMods.isEmpty()) {
			SbsCore.LOGGER.warn("Путевой компас отключён. Нет модов {}", missingMods);
			return;
		}
		Registry.register(BuiltInRegistries.TICKET_TYPE, Identifier.parse("sbs_core:compass"), StructureSearch.SEARCH);
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> reset());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
	}

	private void reset() {
		requests.clear();
		ready.clear();
		cache.invalidateAll();
	}

	static boolean unlocked(Scoreboard board) {
		var tech = board.getObjective("tlr_tech");
		if (tech == null || tech.getCriteria() != ObjectiveCriteria.DUMMY) return false;
		var five = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#five"), tech);
		var reactor = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#reactor"), tech);
		return five != null && five.value() == 1 && reactor != null && reactor.value() == 1;
	}

	private InteractionResult use(Player player, Level level, InteractionHand hand) {
		var stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || stack.getItem() != Items.COMPASS || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		var target = Destination.read(stack);
		boolean sneak = player.isShiftKeyDown();
		if (target == null && (!sneak || stack.has(DataComponents.LODESTONE_TRACKER)
				|| !player.getOffhandItem().isEmpty())) return InteractionResult.PASS;
		if (!missingMods.isEmpty()) {
			if (player instanceof ServerPlayer user) tell(user, "disabled", String.join(", ", missingMods));
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer user) {
			if (!unlocked(level.getScoreboard())) {
				if (target != null) stack.set(DataComponents.LODESTONE_TRACKER, Destination.UNSET);
				tell(user, "locked");
			} else if (stack.getCount() != 1) {
				tell(user, "single");
			} else if (sneak) {
				requests.remove(user.getUUID());
				var selected = Destination.switchTarget(stack);
				tell(user, "selected", selected.title(), selected.world());
			} else if (level.dimension() != target.dimension) {
				tell(user, "dimension", target.title(), target.world());
			} else {
				begin(user, stack, target);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private void begin(ServerPlayer player, ItemStack stack, Destination target) {
		var id = player.getUUID();
		long now = player.level().getServer().overworld().getGameTime();
		long remaining = ready.getOrDefault(id, 0L) - now;
		if (requests.containsKey(id)) {
			tell(player, "search", target.title());
		} else if (remaining > 0) {
			tell(player, "wait", (remaining + 19) / 20);
		} else {
			stack.set(DataComponents.LODESTONE_TRACKER, Destination.UNSET);
			var search = new StructureSearch(player.level(), player.blockPosition(), target);
			requests.put(id, new Request(stack, target, search, now + TIMEOUT));
			ready.put(id, now + COOLDOWN);
			tell(player, "search", target.title());
		}
	}

	private void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		ready.values().removeIf(until -> until <= now);
		// Общий бюджет на сервер: один шаг за тик, по очереди между игроками.
		var entry = requests.pollFirstEntry();
		if (entry == null) return;
		var player = server.getPlayerList().getPlayer(entry.getKey());
		var request = entry.getValue();
		if (player == null || !player.isAlive() || player.isSpectator() || player.getMainHandItem() != request.stack
				|| request.stack.getCount() != 1 || Destination.read(request.stack) != request.target
				|| player.level().dimension() != request.target.dimension || !unlocked(server.getScoreboard())) return;
		try {
			if (now >= request.deadline) {
				tell(player, "error");
			} else if (!request.search.advance(cache)) {
				requests.put(entry.getKey(), request);
			} else if (request.search.result() == null) {
				tell(player, "missing", request.target.title(), request.target.radius);
			} else {
				var pos = request.search.result();
				var point = GlobalPos.of(request.target.dimension, pos);
				request.stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(point), false));
				long distance = Math.round(Math.hypot(pos.getX() - player.getX(), pos.getZ() - player.getZ()));
				tell(player, "found", request.target.title(), distance);
			}
		} catch (RuntimeException e) {
			SbsCore.LOGGER.warn("Не удалось найти цель компаса {}", request.target, e);
			tell(player, "error");
		}
	}

	private static void tell(ServerPlayer player, String key, Object... args) {
		player.sendOverlayMessage(Component.translatable("navigation.sbs_core." + key, args));
	}
}
