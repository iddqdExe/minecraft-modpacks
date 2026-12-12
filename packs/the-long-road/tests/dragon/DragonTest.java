package tlr;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Прогон отдельного сервера. Босса, портал и награды создаёт игра.
public final class DragonTest implements DedicatedServerModInitializer {
    private final String mode = System.getProperty("tlr.case");
    private final String stage = System.getProperty("tlr.stage");
    private final boolean restart = stage.equals("restart");
    private MinecraftServer server;
    private ServerLevel end;
    private ServerPlayer player;
    private int tick, spawned, lastTime, changes;
    private boolean done;

    @Override public void onInitializeServer() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (done) return;
            server = s;
            end = s.getLevel(Level.END);
            try {
                tick++;
                step();
                check(tick < 4000, "Истекло время");
            } catch (Throwable ex) {
                ex.printStackTrace();
                finish(false);
            }
        });
    }

    private void finish(boolean ok) {
        done = true;
        if (player != null) server.getPlayerList().remove(player);
        System.out.println("TLR " + (ok ? "PASS " : "FAIL ") + mode + " " + stage);
        server.halt(false);
    }

    private void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(tick + ": " + reason);
    }

    private void command(String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd);
    }

    private int score(Object holder, String objective) {
        var board = server.getScoreboard();
        var obj = board.getObjective(objective);
        if (obj == null) return -2;
        var info = board.getPlayerScoreInfo(holder instanceof ScoreHolder h ? h :
                ScoreHolder.forNameOnly(holder.toString()), obj);
        return info == null ? -1 : info.value();
    }

    private int enabled() {
        return score("#stellarity.config", "stellarity.config.enable_ender_dragon");
    }

    private void enter() {
        var profile = new GameProfile(UUID.fromString("5b66fee6-66a3-4298-a437-f4d8ec201f43"), "DragonTest");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        player = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPermanentlyInvulnerable(true);
        player.teleportTo(end, 10.5, 68, 0.5, Set.of(), 0, 0, true);
        // При tick sprint сервер успевает отсчитать сотни тиков до появления соседних чанков.
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) end.getChunk(x, z);
        }
    }

    private boolean has(String name) {
        var advancement = server.getAdvancements().get(Identifier.parse(name));
        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private int count(String tag) {
        int n = 0;
        for (var entity : end.getAllEntities()) if (entity.entityTags().contains(tag)) n++;
        return n;
    }

    private List<EndCrystal> crystals() {
        return end.getEntitiesOfClass(EndCrystal.class, new AABB(-110, 0, -110, 110, 170, 110));
    }

    private void verifyOuterEnd() {
        var resources = server.getResourceManager();
        for (String file : List.of("minecraft:structure/end_city/base_floor.nbt",
                "minecraft:worldgen/structure/stronghold.json", "minecraft:dimension/the_end.json",
                "stellarity:loot_table/dragons_den.json", "stellarity:function/mechanic/main.mcfunction")) {
            var source = resources.getResource(Identifier.parse(file)).orElseThrow().sourcePackId();
            check(source.equals("stellarity"), file + " из " + source);
        }
        var structures = end.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var city = structures.get(Identifier.parse("minecraft:end_city")).orElseThrow();
        var pos = end.findNearestMapStructure(HolderSet.direct(city), BlockPos.ZERO, 100, false);
        check(pos != null, "Город Энда не найден");
        var start = end.getChunkAt(pos).getStartForStructure(city.value());
        check(start != null && start.isValid() && !start.getPieces().isEmpty(), "Нет частей города");
        System.out.println("TLR city=" + pos + " pieces=" + start.getPieces().size()
                + " biome=" + end.getBiome(pos).unwrapKey().orElseThrow().identifier());
    }

    private void inspectIsland() {
        var exit = new ArrayList<BlockPos>();
        var eggs = new ArrayList<BlockPos>();
        var gateways = new ArrayList<BlockPos>();
        for (var pos : BlockPos.betweenClosed(-5, 40, -5, 5, 265, 5)) {
            var state = end.getBlockState(pos);
            if (state.is(Blocks.END_PORTAL)) exit.add(pos.immutable());
            if (state.is(Blocks.DRAGON_EGG)) eggs.add(pos.immutable());
        }
        for (int y : new int[]{75, 92}) {
            for (var pos : BlockPos.betweenClosed(-100, y, -100, 100, y, 100)) {
                if (end.getBlockState(pos).is(Blocks.END_GATEWAY)) gateways.add(pos.immutable());
            }
        }
        int xp = 0;
        var items = new ArrayList<String>();
        for (var entity : end.getAllEntities()) {
            if (entity instanceof ExperienceOrb orb) xp += orb.getValue();
            if (entity instanceof ItemEntity item && item.distanceToSqr(0, 62, 0) < 225)
                items.add(item.getItem().toString());
        }
        System.out.println("TLR island tick=" + tick + " exit=" + exit.size()
                + " y=" + (exit.isEmpty() ? "-" : exit.getFirst().getY()) + " eggs=" + eggs
                + " gateways=" + gateways + " xp=" + xp + " drops=" + items
                + " altar=" + count("stellarity.altar_of_the_accursed_activated")
                + " killed=" + has("minecraft:end/kill_dragon") + " book=" + has("sbs_core:era_8/dragon")
                + " respawn=" + has("minecraft:end/respawn_dragon"));
        check(exit.size() == 20 && eggs.size() == 1, "Выход или яйцо");
        check(gateways.size() == (restart && victory != 0 ? 2 : 1), "Врата");
        check(has("minecraft:end/kill_dragon") && has("sbs_core:era_8/dragon"), "Достижения");
        check(count("stellarity.altar_of_the_accursed_activated") == 1, "Алтарь");
        if (victory != 0) {
            check(end.getBlockState(new BlockPos(1, 190, 1)).is(Blocks.END_STONE), "Нет блока над фонтаном");
            check(xp > 0 && items.stream().anyMatch(i -> i.contains("phantom_membrane")), "Награды");
            check(has("stellarity:dragons_den/god_slayer") == restart, "Номер победы");
            check(has("stellarity:dragons_den/sacrificial_ritual") == restart, "Ритуал");
            if (restart) check(has("minecraft:end/respawn_dragon"), "Возрождение");
            usePortal(exit.getFirst());
        } else portalY = exit.getFirst().getY();
    }

    private int portalY;

    private void collectRewards() {
        // Сфера опыта на краю фонтана мешает установке кристалла. Имитируем подбор
        // игроком, в том числе для объединённых сфер. Берём снимок до изменения списка.
        var area = new AABB(-15, 50, -15, 15, 100, 15);
        for (var orb : end.getEntitiesOfClass(ExperienceOrb.class, area)) {
            player.takeXpDelay = 0;
            orb.playerTouch(player);
        }
        for (var item : end.getEntitiesOfClass(ItemEntity.class, area)) item.playerTouch(player);
        if (tick == 380) {
            int remaining = end.getEntitiesOfClass(ExperienceOrb.class, area).size();
            System.out.println("TLR collected xpLevel=" + player.experienceLevel + " remaining=" + remaining);
            check(remaining == 0 && player.getInventory().countItem(Items.PHANTOM_MEMBRANE) > 0, "Подбор наград");
        }
    }

    private void usePortal(BlockPos pos) {
        // У встроенного игрока нет клиента, который подтвердил бы загрузку измерения.
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.setPortalCooldown(0);
        player.snapTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 0, 0);
        var state = end.getBlockState(pos);
        check(state.is(Blocks.END_PORTAL) && player.canUsePortal(false), "Контакт с выходом");
        System.out.println("TLR contact=" + pos + " credits=" + player.seenCredits);
        state.entityInside(end, pos, player, InsideBlockEffectApplier.NOOP, true);
        player.doTick();
    }

    private void acceptCredits() {
        System.out.println("TLR won=" + player.wonGame + " credits=" + player.seenCredits);
        check(player.seenCredits && (restart || player.wonGame), "Титры первой победы");
        if (player.wonGame) {
            var listener = player.connection;
            listener.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            player = listener.getPlayer();
        }
    }

    private void placeCrystals(int height) {
        for (var side : Direction.Plane.HORIZONTAL) {
            var pos = new BlockPos(0, height, 0).relative(side, 3);
            check(end.getBlockState(pos).is(Blocks.BEDROCK), "Край фонтана " + pos);
            var stack = new ItemStack(Items.END_CRYSTAL);
            player.snapTo(pos.getX() + 0.5, height + 3, pos.getZ() + 0.5, 0, 90);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            player.gameMode.useItemOn(player, end, stack, InteractionHand.MAIN_HAND, hit);
            check(stack.isEmpty(), "Не поставлен кристалл " + pos);
        }
        player.snapTo(10.5, 68, 0.5, 0, 0);
        check(crystals().size() == 4, "Кристаллы ритуала");
    }

    private Object recipes;
    private int victory, cleared, reload, strike, progress;
    private boolean half, quarter, respawning;
    private UUID boss;

    private void prepare() {
        System.out.println("TLR load config=" + enabled() + " tick=" +
                server.getFunctions().getTag(Identifier.parse("minecraft:tick")).stream().map(f -> f.id()).toList());
        if (mode.equals("setting")) command("scoreboard players set #stellarity.config stellarity.config.enable_ender_dragon 0");
        if (!restart) {
            // Предусловия книги заменяют прохождение предыдущих глав, но не победу.
            command("scoreboard objectives add tlr_eyes dummy");
            for (var key : "enabled exotic wither guardian magical cold lost rogue evil corrupted cryptic black witch".split(" ")) {
                command("scoreboard players set #" + key + (key.equals("enabled") ? "" : "_eye") + " tlr_eyes 1");
            }
        }
        enter();
        check(score("#2", "sbs_core.const") == 2, "Не сработал sbs_core:load");
        server.tickRateManager().requestGameToSprint(3800);
    }

    private void step() {
        if (tick == 10) prepare();
        if (player == null) return;
        var bosses = end.getDragons().stream().filter(d -> !d.entityTags().contains("trueEnding_mirrordragon")).toList();
        check(bosses.size() <= 1, "Два босса");
        var dragon = bosses.isEmpty() ? null : bosses.getFirst();
        if (tick % 100 == 0 || dragon != null && spawned == 0) {
            System.out.println("TLR tick=" + tick + " config=" + enabled() + " crystals=" + crystals().size()
                    + " previous=" + end.getDragonFight().hasPreviouslyKilledDragon()
                    + " portal=" + count("stellarity.exit_portal") + " altar=" + count("stellarity.altar_of_the_accursed")
                    + " TE=" + count("trueEnding_endspike_caged")
                    + " dragon=" + (dragon == null ? "-" : dragon.getHealth() + "/" + dragon.getMaxHealth()
                    + " time=" + score(dragon,"trueEnding_bosstime") + " " + dragon.entityTags()));
        }
        if (mode.equals("stellarity")) {
            if (tick == 450) {
                check(enabled() == 1 && count("stellarity.exit_portal") == 1 && dragon == null, "Одиночная Stellarity");
                finish(true);
            }
            return;
        }
        if (mode.equals("pair")) {
            check(enabled() == 0, "Настройка Stellarity");
            check(count("stellarity.ender_dragon") == 0 && count("stellarity.respawn_dragon") == 0
                    && count("stellarity.dragon_marker") == 0, "Второй сценарий");
            for (var id : List.of("stellarity:ender_dragon", "stellarity:crystal_count")) {
                check(server.getCustomBossEvents().get(Identifier.parse(id)).getPlayers().isEmpty(), "Полоса " + id);
            }
        }
        if (restart && tick == 280) inspectIsland();
        if (restart && tick > 280 && tick <= 380) collectRewards();
        if (restart && tick == 381) placeCrystals(portalY);
        if (score("respawn_ender_dragon", "trueEnding_storage") > 30) respawning = true;
        if (dragon != null) {
            if (spawned == 0) {
                spawned = tick;
                boss = dragon.getUUID();
            }
            check(boss.equals(dragon.getUUID()), "Смена дракона");
            if (tick - spawned >= 50) fight(dragon);
        } else if (spawned != 0 && !mode.equals("setting")) {
            check(half && quarter && progress > 10 && changes > 20, "Не было фаз True Ending");
            if (victory == 0) {
                victory = tick;
                // Имитация моста игрока, перекрывающего небо над точкой проверки.
                command("execute in minecraft:the_end run setblock 1 190 1 end_stone");
            }
            if (tick == victory + 200) inspectIsland();
            if (tick == victory + 210) acceptCredits();
            if (tick == victory + 240) {
                check(player.level() == server.overworld() && player.isAlive() && !player.wonGame, "Не работает выход");
                System.out.println("TLR return=" + player.level().dimension().identifier());
                if (restart) verifyOuterEnd();
                finish(true);
            }
        }
        if (tick == (restart ? 2100 : 1000)) check(spawned != 0 && cleared != 0, "Нет устойчивого боя");
    }

    private void fight(EnderDragon d) {
        check(d.getMaxHealth() == 300 && d.entityTags().contains("trueEnding_dragon_particlechecked")
                && !d.entityTags().contains("stellarity.ender_dragon"), "Не единственный контроллер True Ending");
        if (cleared == 0) {
            if (reload == 0) {
                check(!restart || respawning, "Нет анимации повторного призыва True Ending");
                check(restart || !has("minecraft:end/kill_dragon") && !has("sbs_core:era_8/dragon"), "Ранняя победа");
                check(d.getHealth() == 300 && crystals().size() == 10, "Здоровье или кристаллы");
                // True Ending начинает поиск вершины только после полной загрузки чанка.
                if (tick - spawned < 500 && (count("trueEnding_endspike_caged") != 2 ||
                        (mode.equals("pair") && count("stellarity.altar_of_the_accursed") == 0))) return;
                check(count("trueEnding_endspike") == 10 && count("trueEnding_endspike_caged") == 2
                        && count("trueEnding_guardphantom") >= 2, "Башни и фантомы");
                System.out.println("TLR towers=10 cages=2 phantoms=" + count("trueEnding_guardphantom"));
                if (mode.equals("true")) {
                    check(enabled() == -2, "Подключён чужой оверлей");
                    finish(true);
                    return;
                }
                check(count("stellarity.altar_of_the_accursed") == 1, "Структура алтаря");
                var chest = (net.minecraft.world.Container) end.getBlockEntity(new BlockPos(7, 60, 0));
                check(chest != null && chest.countItem(Items.END_CRYSTAL) == 4, "Лут логова");
                recipes = server.getRecipeManager();
                reload = tick;
                // Как после ручного сброса авторской настройки перед перезагрузкой.
                command("scoreboard players set #stellarity.config stellarity.config.enable_ender_dragon 1");
                command("reload");
                return;
            }
            if (recipes == server.getRecipeManager() || tick < reload + 30) return;
            System.out.println("TLR reload " + boss + " " + d.getHealth() + " config=" + enabled()
                    + " crystals=" + score("crystals_left", "trueEnding_storage") + " phantoms=" + count("trueEnding_guardphantom"));
            check(d.getHealth() == 300 && score("crystals_left", "trueEnding_storage") == 10, "После reload");
            for (var crystal : crystals()) crystal.hurtServer(end, end.damageSources().playerAttack(player), 10);
            cleared = tick;
            return;
        }
        int time = score(d, "trueEnding_bosstime");
        if (time >= 0 && time != lastTime) changes++;
        lastTime = time;
        if (time >= 5000 && time < 5045) progress++;
        half |= d.entityTags().contains("trueEnding_halfhealth");
        quarter |= d.entityTags().contains("trueEnding_quarterhealth");
        if (tick - cleared > 70 && tick - strike > 55 && d.getHealth() > 0 && !d.isPermanentlyInvulnerable()) {
            strike = tick;
            float amount = d.getHealth() > 200 ? 135 : d.getHealth() > 100 ? 85 : 999;
            d.hurt(end, d.head, end.damageSources().playerAttack(player), amount);
            System.out.println("TLR strike " + amount + " hp=" + d.getHealth() + " phases=" + progress + "/" + half + "/" + quarter);
        }
    }
}
