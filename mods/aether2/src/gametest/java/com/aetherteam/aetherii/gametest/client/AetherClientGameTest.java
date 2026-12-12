package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.block.natural.OrangeTreeBlock;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.passive.Sheepuff;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import com.aetherteam.aetherii.client.event.listeners.RenderingChecks;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.block.portal.AetherPortalForcer;
import com.aetherteam.aetherii.client.AetherIIAtlases;
import com.aetherteam.aetherii.client.renderer.item.model.CopyBlockSpecialRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeStorage;
import com.aetherteam.aetherii.client.gui.screen.inventory.AltarScreen;
import com.aetherteam.aetherii.client.sound.AetherIISoundEvents;
import com.aetherteam.aetherii.client.sound.instance.MusicSoundInstance;
import com.aetherteam.aetherii.inventory.menu.AltarMenu;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.mixin.mixins.client.accessor.MusicManagerAccessor;
import com.aetherteam.cumulus.mixin.extensions.EntityRenderStateExtension;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.aetherteam.aetherii.data.resources.registries.AetherIIDimensions.AETHER_HOLY_ISLES_LEVEL;

@SuppressWarnings("UnstableApiUsage")
public class AetherClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            var server = world.getServer();
            connection.waitForChunksRender();
            context.runOnClient(AetherClientGameTest::checkAssets);
            context.runOnClient(RenderingChecks::verify);

            // Секция с травой уже могла отрисоваться до установки светокамня.
            var before = context.computeOnClient(mc -> mc.levelRenderer.visibleSections().stream()
                    .map(section -> section.getSectionMesh()).toList());
            BlockPos portal = server.computeOnServer(AetherClientGameTest::buildEntrance);
            connection.waitForClientboundPackets();
            context.waitFor(mc -> mc.level.getBlockState(portal).is(AetherIIBlocks.AETHER_PORTAL));
            connection.waitForChunksRender();
            photographPortal(context, portal, before, "aether-portal");
            context.runOnClient(mc -> ParticleChecks.verify(mc, portal));

            BlockPos altar = portal.offset(-2, 0, -2);
            int menuId = server.computeOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                level.getBlockState(altar).useWithoutItem(level, player,
                        new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false));
                if (!(player.containerMenu instanceof AltarMenu menu)) {
                    throw new AssertionError("Сервер не открыл меню алтаря");
                }
                return menu.containerId;
            });
            context.waitForScreen(AltarScreen.class);
            context.runOnClient(mc -> {
                var menu = ((AltarScreen) mc.gui.screen()).getMenu();
                check(menu == mc.player.containerMenu && menu.containerId == menuId, "Разные меню алтаря");
            });
            context.takeScreenshot("aether-altar");
            context.runOnClient(mc -> mc.player.closeContainer());
            connection.waitForServerboundPackets();

            // Перемещаем игрока только внутрь рамки. Смену измерения и поиск выхода выполняет сам портал.
            var companion = server.computeOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                check(player.getInventory().add(new ItemStack(AetherIIItems.GOLDEN_AMBER, 3)), "Не удалось выдать янтарь");
                var bunny = CompanionFixture.spawn(player, portal.north(2));
                check(player.teleportTo(player.level(), portal.getX() + 0.5, portal.getY(), portal.getZ() + 0.5,
                        Set.of(), 0, 0, true), "Не удалось встать в портал");
                check(bunny.activeFor(player), "Спутник должен оставаться рядом до смены измерения");
                return bunny;
            });
            context.waitFor(mc -> mc.level != null && mc.level.dimension() == AETHER_HOLY_ISLES_LEVEL
                    && mc.player != null && mc.gui.screen() == null, 1800);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                check(player.level() == s.getLevel(AETHER_HOLY_ISLES_LEVEL), "Сервер остался в исходном мире");
                check(companion.storedBy(player), "Спутник не вернулся в колокольчик при переходе в Holy Isles");
                check(s.overworld().getEntity(companion.id()) == null && player.level().getEntity(companion.id()) == null,
                        "После возврата в колокольчик осталась живая копия спутника");
            });
            context.waitFor(mc -> mc.player != null && companion.storedBy(mc.player), 200);
            // Ждём загрузку чанка с выходом и видимые секции независимо от отрисовки дальних чанков.
            context.waitFor(mc -> mc.level != null && mc.level.dimension() == AETHER_HOLY_ISLES_LEVEL
                    && mc.player != null && mc.level.hasChunkAt(mc.player.blockPosition())
                    && !mc.levelRenderer.visibleSections().isEmpty()
                    && BlockPos.betweenClosedStream(mc.player.blockPosition().offset(-2, -2, -2),
                            mc.player.blockPosition().offset(2, 2, 2))
                    .anyMatch(pos -> mc.level.getBlockState(pos).is(AetherIIBlocks.AETHER_PORTAL)), 600);
            BlockPos exitFrame = context.computeOnClient(mc -> {
                var pos = mc.player.blockPosition();
                var bottom = BlockPos.betweenClosedStream(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))
                        .filter(p -> mc.level.getBlockState(p).is(AetherIIBlocks.AETHER_PORTAL))
                        .findFirst().orElseThrow().immutable();
                while (mc.level.getBlockState(bottom.below()).is(AetherIIBlocks.AETHER_PORTAL)) bottom = bottom.below();
                while (mc.level.getBlockState(bottom.west()).is(AetherIIBlocks.AETHER_PORTAL)) bottom = bottom.west();
                return bottom;
            });
            // Выходим за рамку, иначе эффект портала закрывает и рамку, и следующую сцену.
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var stand = exitFrame.west(4);
                var level = player.level();
                level.setBlockAndUpdate(stand.below(), AetherIIBlocks.HOLYSTONE.defaultBlockState());
                level.setBlockAndUpdate(stand, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(stand.above(), Blocks.AIR.defaultBlockState());
                check(player.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                        Set.of(), 0, 0, true), "Не удалось выйти из рамки");
            });
            connection.waitForClientboundPackets();
            // После первой загрузки островов соседние секции ещё могут ждать своей очереди.
            context.waitTicks(80);
            photographPortal(context, exitFrame, List.of(), "aether-holy-isles");

            var plot = exitFrame.above(12);
            int sheepId = server.computeOnServer(s -> pasture(s, plot));
            connection.waitForClientboundPackets();
            context.waitFor(mc -> mc.level.getEntity(sheepId) instanceof Sheepuff sheep
                    && sheep.getColor() == Sheepuff.SheepuffColor.CYAN && sheep.getPuffed()
                    && mc.level.getBlockState(plot.west(2).above()).is(AetherIIBlocks.ORANGE_TREE)
                    && mc.level.getBlockState(plot.east(2)).is(AetherIIBlocks.SKYROOT_BED), 400);
            photographPasture(context, plot);
            for (int layer = 1; layer <= 2; layer++) {
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var sheep = (Sheepuff) player.level().getEntity(sheepId);
                    var hand = InteractionHand.OFF_HAND;
                    var held = player.getItemInHand(hand);
                    try {
                        player.setItemInHand(hand, Items.SHEARS.getDefaultInstance());
                        sheep.mobInteract(player, hand);
                    } finally {
                        player.setItemInHand(hand, held);
                    }
                });
                boolean shorn = layer == 2;
                context.waitFor(mc -> mc.level.getEntity(sheepId) instanceof Sheepuff sheep
                        && !sheep.getPuffed() && sheep.isSheared() == shorn, 200);
            }

            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                check(player.getInventory().countItem(AetherIIItems.GOLDEN_AMBER) == 3, "Потерян янтарь при входе");
                var exit = new AetherPortalForcer(level).findClosestPortalPosition(player.blockPosition(), level.getWorldBorder())
                        .orElseThrow(() -> new AssertionError("Нет обратного портала в индексе POI"));
                while (level.getBlockState(exit.below()).is(AetherIIBlocks.AETHER_PORTAL)) exit = exit.below();
                check(player.teleportTo(level, exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5,
                        Set.of(), 0, 0, true), "Не удалось встать в обратный портал");
                // Пропускаем только паузу после перехода. Поиск исходной рамки выполняет AetherPortalBlock.
                player.setPortalCooldown(0);
            });
            context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD
                    && mc.player != null && mc.gui.screen() == null, 1800);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                check(player.level() == s.overworld() && player.blockPosition().distSqr(portal) <= 16,
                        "Возврат мимо исходной рамки");
                check(player.getInventory().countItem(AetherIIItems.GOLDEN_AMBER) == 3, "Изменился инвентарь при возврате");
            });
        }
    }

    private static int pasture(MinecraftServer server, BlockPos center) {
        var world = server.getLevel(AETHER_HOLY_ISLES_LEVEL);
        for (var p : BlockPos.betweenClosed(center.offset(-3, -1, -2), center.offset(3, -1, 2))) {
            boolean rim = Math.abs(p.getX() - center.getX()) == 3;
            world.setBlockAndUpdate(p, (rim ? AetherIIBlocks.COLD_AERCLOUD : AetherIIBlocks.AETHER_GRASS_BLOCK).defaultBlockState());
        }
        OrangeTreeBlock.placeAt(world, AetherIIBlocks.ORANGE_TREE.defaultBlockState().setValue(OrangeTreeBlock.AGE, 4),
                center.west(2), Block.UPDATE_CLIENTS);
        var bed = AetherIIBlocks.SKYROOT_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        world.setBlock(center.east(2), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        world.setBlock(center.east(2).south(), bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        var sheep = new Sheepuff(AetherIIEntityTypes.SHEEPUFF, world);
        sheep.snapTo(center, 150, 0);
        sheep.setNoAi(true);
        sheep.setColor(Sheepuff.SheepuffColor.CYAN);
        sheep.ate();
        sheep.ate();
        check(world.addFreshEntity(sheep), "Не удалось создать Sheepuff");
        return sheep.getId();
    }

    private static void photographPasture(ClientGameTestContext context, BlockPos plot) {
        var previous = context.computeOnClient(Minecraft::getCameraEntity);
        try {
            context.runOnClient(mc -> {
                var camera = new Marker(EntityTypes.MARKER, mc.level);
                var view = Vec3.atCenterOf(plot).add(0, 2.5, -6);
                camera.snapTo(view.x, view.y - camera.getEyeHeight(), view.z, 0, 21);
                mc.setCameraEntity(camera);
            });
            context.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(plot, 0), 400);
            context.waitTicks(45);
            context.takeScreenshot("aether-pasture");
        } finally {
            context.runOnClient(mc -> mc.setCameraEntity(previous));
        }
    }

    private static void photographPortal(ClientGameTestContext context, BlockPos portal, List<SectionMesh> before, String name) {
        // Рамка 4×5 вдоль X. Камера не добавляется в мир, игрок остаётся на месте даже у выхода над пустотой.
        Vec3 center = Vec3.atCenterOf(portal).add(0.5, 1, 0);
        var previous = context.computeOnClient(Minecraft::getCameraEntity);
        try {
            Vec3 eye = context.computeOnClient(mc -> {
                Vec3 view = portalView(mc, center);
                Vec3 delta = center.subtract(view);
                var camera = new Marker(EntityTypes.MARKER, mc.level);
                camera.snapTo(view.x, view.y - camera.getEyeHeight(), view.z,
                        (float) Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                        (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
                mc.setCameraEntity(camera);
                return view;
            });
            context.waitTicks(20);
            context.waitFor(mc -> portalInFrame(mc, portal, before, eye), 900);
            // Даём завершиться обновлениям освещения и очереди кадров после смены камеры.
            context.waitTicks(40);
            context.waitFor(mc -> portalInFrame(mc, portal, before, eye), 300);
            context.takeScreenshot(name);
        } finally {
            context.runOnClient(mc -> mc.setCameraEntity(previous));
        }
    }

    private static Vec3 portalView(Minecraft mc, Vec3 center) {
        // На острове с одной стороны рамки может быть склон. Смотрим с открытой стороны.
        Vec3 best = center.add(2.5, 2, -7);
        int bestScore = -1;
        for (double rise : new double[]{2, 4, 6}) {
            for (double side : new double[]{-7, 7}) {
                Vec3 eye = center.add(2.5, rise, side);
                int score = 0;
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        var ray = new ClipContext(eye, center.add(x, y, 0), ClipContext.Block.VISUAL,
                                ClipContext.Fluid.NONE, mc.player);
                        if (mc.level.clip(ray).getType() == HitResult.Type.MISS) score++;
                    }
                }
                if (score > bestScore) {
                    best = eye;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    private static boolean portalInFrame(Minecraft mc, BlockPos portal, List<SectionMesh> before, Vec3 eye) {
        if (mc.level == null || mc.gui.screen() != null || mc.gui.overlay() != null
                || mc.gameRenderer.mainCamera().position().distanceToSqr(eye) > 0.04) return false;
        long fade = Math.round(mc.options.chunkSectionFadeInTime().get() * 1000);
        for (int x = -1; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                var pos = portal.offset(x, y, 0);
                boolean frame = x == -1 || x == 2 || y == -1 || y == 3;
                if (!mc.level.hasChunkAt(pos) || !mc.level.getBlockState(pos).is(frame ? Blocks.GLOWSTONE : AetherIIBlocks.AETHER_PORTAL))
                    return false;
                if (!mc.levelRenderer.isSectionCompiledAndVisible(pos, fade)) return false;
                var section = mc.levelRenderer.viewArea().getRenderSectionAt(pos);
                if (section == null || section.getSectionNode() != SectionPos.asLong(pos)
                        || !mc.levelRenderer.visibleSections().contains(section)
                        || !section.getSectionMesh().hasRenderableLayers()
                        || before.contains(section.getSectionMesh())
                        || section.getVisibility(Util.getMillis(), fade) < 0.95F) return false;
            }
        }
        return true;
    }

    private static BlockPos buildEntrance(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        var level = player.level();
        BlockPos portal = player.blockPosition().south(5);
        for (int x = -1; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                boolean frame = x == -1 || x == 2 || y == -1 || y == 3;
                level.setBlockAndUpdate(portal.offset(x, y, 0), (frame ? Blocks.GLOWSTONE : Blocks.AIR).defaultBlockState());
            }
        }
        level.setBlockAndUpdate(portal, Blocks.WATER.defaultBlockState());
        check(level.getBlockState(portal).is(AetherIIBlocks.AETHER_PORTAL), "Вода не активировала рамку");
        BlockPos altar = portal.offset(-2, 0, -2);
        level.setBlockAndUpdate(altar, AetherIIBlocks.ALTAR.defaultBlockState());
        level.setBlockAndUpdate(altar.west(), AetherIIBlocks.HOLYSTONE_FURNACE.defaultBlockState());
        BlockPos sign = portal.offset(2, 0, -2);
        level.setBlockAndUpdate(sign.below(), AetherIIBlocks.SKYROOT_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(sign, AetherIIBlocks.SKYROOT_SIGN.defaultBlockState());
        level.setBlockAndUpdate(sign.east(), AetherIIBlocks.BLUE_AERCLOUD.defaultBlockState());
        return portal;
    }

    private static SoundInstance menuTrack;

    public static void recordMusic(SoundInstance sound) {
        if (sound.getIdentifier().equals(AetherIISoundEvents.BLOCK_AETHER_PORTAL_AMBIENT.location())) {
            ParticleChecks.ambientSounds++;
        }
        if (sound.getIdentifier().equals(AetherIISoundEvents.MUSIC_MENU.location())) {
            menuTrack = sound;
        }
    }

    private static void checkAssets(Minecraft mc) {
        var renderer = new CopyBlockSpecialRenderer(mc.getAtlasManager(), AetherIIBlocks.LOCKED_BLOCK.builtInRegistryHolder(),
                Identifier.parse("aether_ii:dungeon_lock"));
        // Jade запрашивает значок блока при наведении на стену подземелья.
        for (Block block : List.of(AetherIIBlocks.HOLYSTONE, Blocks.CHEST, Blocks.AIR)) {
            var collector = new SubmitNodeStorage();
            renderer.submit(block.defaultBlockState(), new PoseStack(), collector, 0, 0, false, 0);
            check(!collector.getSubmitsPerOrder().isEmpty(), "Нет геометрии значка для " + block);
        }
        menuTrack = null;
        var manager = new MusicManager(mc);
        manager.startPlaying(new Music(Holder.direct(AetherIISoundEvents.MUSIC_MENU), 0, 0, true));
        var current = ((MusicManagerAccessor) manager).aether_ii$getCurrentMusic();
        manager.stopPlaying();
        check(current == menuTrack && menuTrack instanceof MusicSoundInstance, "SoundManager получил другой трек, чем MusicManager");
        check(((MusicManagerAccessor) manager).aether_ii$getCurrentMusic() == null, "После stopPlaying остался трек");
        var stateId = (EntityRenderStateExtension) new EntityRenderState();
        check(Util.NIL_UUID.equals(stateId.cumulus$getUUID()), "Cumulus генерирует случайный UUID для пустого кадра");
        stateId.cumulus$setUUID(mc.player.getUUID());
        check(mc.player.getUUID().equals(stateId.cumulus$getUUID()), "Cumulus не подставил UUID сущности");
        for (String path : List.of("aether_ii:models/block/skyroot_sign_rot_0.json",
                "minecraft:models/block/frosted_ice_0.json", "minecraft:models/block/frosted_ice_1.json",
                "minecraft:models/block/frosted_ice_2.json", "minecraft:models/block/frosted_ice_3.json",
                "aether_ii:textures/palettes/armor_styles/color_palettes/arkenium.png",
                "aether_ii:shaders/core/cloud_cover.fsh", "aether_ii:shaders/core/entity_dither.fsh",
                "nitrogen_internals:lang/en_us.json")) {
            var resource = mc.getResourceManager().getResource(Identifier.parse(path))
                    .orElseThrow(() -> new AssertionError("Нет ресурса " + path));
            check("aether_ii/assets".equals(resource.sourcePackId()), "Чужой источник " + path + " " + resource.sourcePackId());
            try (var stream = resource.open()) {
                check(stream.read() >= 0, "Пустой ресурс " + path);
            } catch (IOException e) {
                throw new AssertionError("Не читается " + path, e);
            }
        }

        checkSprites(mc, AetherIIAtlases.ARMOR_STYLES_ID, "armor_styles/entity/humanoid/guard_arkenium");
        checkSprites(mc, AetherIIAtlases.MOA_EYES_ID, "entity/mobs/moa/moa_eyes_blue");
        checkSprites(mc, AetherIIAtlases.MOA_FEATHER_ID, "entity/mobs/moa/moa_feather_curved_black");
        checkSprites(mc, AetherIIAtlases.MOA_KERATIN_ID, "entity/mobs/moa/moa_keratin_blue");
        checkSprites(mc, AetherIIAtlases.SAGE_CHEST_ID, "entity/sage_chest/sage_chest");
        checkSprites(mc, AetherIIAtlases.ALKAHEST_PURIFIER_ID, "entity/alkahest_purifier/alkahest_purifier_0");
        checkSprites(mc, AetherIIAtlases.SENTRY_CRATE_ID, "entity/sentry_crate/left/sentry_crate_0");
        checkSprites(mc, AetherIIAtlases.SENTRY_SPAWNER_ID, "entity/sentry_spawner/piston_on");
        checkSprites(mc, AtlasIds.ITEMS, "item/golden_amber");
        checkSprites(mc, AtlasIds.PARTICLES, "alkahest_0");
        var blocks = checkSprites(mc, AtlasIds.BLOCKS, "block/holystone", "block/skyroot_planks",
                "block/skyroot_sign", "block/skyroot_hanging_sign", "block/mural", "block/altar_top");
        for (String id : List.of("skyroot_sign", "skyroot_hanging_sign", "altar", "golden_amber")) {
            var model = mc.getModelManager().getItemModel(Identifier.fromNamespaceAndPath("aether_ii", id));
            check(model != null && !(model instanceof MissingItemModel), "Нет модели предмета " + id);
        }

        var models = mc.getModelManager().getBlockStateModelSet();
        var random = RandomSource.create(0);
        var sides = new ArrayList<>(List.of(Direction.values()));
        sides.add(null); // Грани, которые не отсекаются по соседнему блоку.
        for (Block block : List.of(AetherIIBlocks.HOLYSTONE, AetherIIBlocks.ALTAR, AetherIIBlocks.SKYROOT_SIGN,
                AetherIIBlocks.SKYROOT_WALL_SIGN, AetherIIBlocks.SKYROOT_HANGING_SIGN, AetherIIBlocks.SKYROOT_WALL_HANGING_SIGN)) {
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var model = models.get(state);
                check(model != models.missingModel(), "Нет модели " + state);
                check(model.particleMaterial().sprite() != blocks.missingSprite(), "Нет текстуры частиц " + state);
                var parts = new ArrayList<BlockStateModelPart>();
                model.collectParts(random, parts);
                int faces = 0;
                for (var part : parts) {
                    for (Direction side : sides) {
                        for (var quad : part.getQuads(side)) {
                            check(quad.materialInfo().sprite() != blocks.missingSprite(), "Нет текстуры грани " + state);
                            faces++;
                        }
                    }
                }
                check(faces != 0, "Пустая геометрия " + state);
            }
        }
    }

    private static TextureAtlas checkSprites(Minecraft mc, Identifier atlasId, String... paths) {
        var atlas = mc.getAtlasManager().getAtlasOrThrow(atlasId);
        for (String path : paths) {
            var sprite = atlas.getSprite(Identifier.fromNamespaceAndPath("aether_ii", path));
            check(sprite != null && sprite != atlas.missingSprite(), "Нет " + path + " в " + atlasId);
        }
        return atlas;
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
