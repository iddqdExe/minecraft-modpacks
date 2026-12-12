package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.api.guidebook.BestiaryEntry;
import com.aetherteam.aetherii.api.guidebook.EffectsEntry;
import com.aetherteam.aetherii.api.guidebook.MutableEntry;
import com.aetherteam.aetherii.api.registries.AetherIIRegistries;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.vehicle.CloudSkiff;
import com.aetherteam.aetherii.inventory.menu.ArkeniumForgeMenu;
import com.aetherteam.aetherii.inventory.menu.GuidebookEquipmentMenu;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.network.packet.serverbound.CheckBestiaryEntryPacket;
import com.aetherteam.aetherii.network.packet.serverbound.CheckEffectsEntryPacket;
import com.aetherteam.aetherii.network.packet.serverbound.ForgeTriggerSoundPacket;
import com.aetherteam.aetherii.network.packet.serverbound.MountJumpedPacket;
import com.aetherteam.aetherii.network.packet.serverbound.OpenGuidebookPacket;
import com.aetherteam.aetherii.network.packet.serverbound.SkiffParticlesPacket;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class NetworkGameTests {
    private static ServerPlayer player(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2))));
        return player;
    }

    @GameTest
    public void forgeSoundOnceEachTick(GameTestHelper helper) {
        var player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        var menu = new ArkeniumForgeMenu(1, player.getInventory()) {
            int plays;
            @Override public void playSound() { plays++; }
        };
        player.containerMenu = menu;
        var request = new ForgeTriggerSoundPacket();
        ForgeTriggerSoundPacket.handleServer(request, player);
        ForgeTriggerSoundPacket.handleServer(request, player);
        helper.assertTrue(menu.plays == 1, "Duplicate forge sound in one tick");
        helper.runAfterDelay(1, () -> {
            ForgeTriggerSoundPacket.handleServer(request, player);
            helper.assertTrue(menu.plays == 2, "Normal forge sound blocked next tick");
            helper.succeed();
        });
    }

    @GameTest
    public void skiffOnlyBroadcastsOneParticleEvent(GameTestHelper helper) {
        var player = player(helper);
        var oldConnection = player.connection;
        var server = helper.getLevel().getServer();
        try {
            // Track actual entity events sent to the rider without a client.
            var observer = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
                int particles;
                @Override public void send(Packet<?> packet) {
                    if (packet instanceof ClientboundEntityEventPacket event && event.getEventId() == CloudSkiff.PARTICLE_EVENT) {
                        particles++;
                    }
                }
            };
            player.setChunkTrackingView(ChunkTrackingView.of(player.chunkPosition(), 3));
            var skiff = helper.spawn(AetherIIEntityTypes.CLOUD_SKIFF, 2, 1, 2);
            helper.assertTrue(player.startRiding(skiff, true, true) && skiff.getControllingPassenger() == player, "No skiff driver");
            var request = new SkiffParticlesPacket(skiff.getId());
            SkiffParticlesPacket.handleServer(new SkiffParticlesPacket(skiff.getId() + 1), player);
            helper.assertTrue(observer.particles == 0, "Invalid skiff ID");
            SkiffParticlesPacket.handleServer(request, player);
            helper.assertTrue(observer.particles == 1, "No particle event for driver");
            SkiffParticlesPacket.handleServer(request, player);
            helper.assertTrue(observer.particles == 1, "Duplicate skiff particle event in one tick");
        } finally {
            player.connection = oldConnection;
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest
    public void creativeGuidebookRejectsInvalidStack(GameTestHelper helper) {
        var player = player(helper);
        player.setGameMode(GameType.CREATIVE);
        var before = player.containerMenu;
        before.setCarried(new ItemStack(Items.STONE));
        OpenGuidebookPacket.handleServer(new OpenGuidebookPacket(new ItemStack(Items.IRON_SWORD, 2)), player);
        helper.assertTrue(player.containerMenu == before && before.getCarried().is(Items.STONE), "Accepted oversized creative cursor");
        var valid = new ItemStack(Items.DIAMOND, 3);
        OpenGuidebookPacket.handleServer(new OpenGuidebookPacket(valid), player);
        helper.assertTrue(player.containerMenu instanceof GuidebookEquipmentMenu
                && ItemStack.matches(valid, player.containerMenu.getCarried()), "Rejected valid creative stack");
        helper.succeed();
    }

    @GameTest
    public void riderCanNotifyOnlyValidMoaJumps(GameTestHelper helper) {
        var player = player(helper);
        var moa = helper.spawn(AetherIIEntityTypes.MOA, 2, 1, 2);
        moa.setPlayerGrown(true);
        moa.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(AetherIIItems.MOA_SADDLE));
        helper.assertTrue(player.startRiding(moa, true, true) && moa.getControllingPassenger() == player, "No Moa rider");
        var request = new MountJumpedPacket(moa.getId());
        moa.setOnGround(false);
        moa.setRemainingStamina(0);
        MountJumpedPacket.handleServer(request, player);
        helper.assertTrue(!moa.isMountJumping(), "Accepted jump without stamina");
        moa.setRemainingStamina(2);
        moa.setJumpCooldown(3);
        MountJumpedPacket.handleServer(request, player);
        helper.assertTrue(!moa.isMountJumping(), "Accepted jump during cooldown");
        moa.setJumpCooldown(0);
        MountJumpedPacket.handleServer(new MountJumpedPacket(moa.getId() + 1), player);
        helper.assertTrue(!moa.isMountJumping(), "Accepted jump on another mount");
        var motion = moa.getDeltaMovement();
        MountJumpedPacket.handleServer(request, player);
        helper.assertTrue(moa.isMountJumping() && !moa.isEntityOnGround(), "Ignored valid rider jump");
        MountJumpedPacket.handleServer(request, player);
        helper.assertTrue(moa.getDeltaMovement().equals(motion), "Notification applied extra impulse");
        helper.assertTrue(moa.getRemainingStamina() == 1 && moa.getJumpCooldown() == 10 && moa.getStaminaHealCooldown() == 300,
                "Server must charge exactly one air jump");
        moa.setMountJumping(false);
        moa.setOnGround(true);
        moa.setEntityOnGround(true);
        moa.setJumpCooldown(0);
        MountJumpedPacket.handleServer(request, player);
        helper.assertTrue(moa.isMountJumping() && moa.getRemainingStamina() == 1, "Ground jump consumed stamina");
        helper.succeed();
    }

    @GameTest
    public void bestiarySyncsOnlyNewlyViewedInfo(GameTestHelper helper) {
        var player = player(helper);
        var entry = new BestiaryEntry.Mutable(player.registryAccess().lookupOrThrow(AetherIIRegistries.BESTIARY_ENTRY)
                .asHolderIdMap().byIdOrThrow(0));
        player.getAttachedOrCreate(AetherIIDataAttachments.GUIDEBOOK_DISCOVERY).getBestiaryEntries().add(entry);
        var packet = new CheckBestiaryEntryPacket(entry.getEntityType().value());
        checkViewing(helper, player, entry, () -> CheckBestiaryEntryPacket.handleServer(packet, player));
    }

    @GameTest
    public void effectsSyncOnlyNewlyViewedInfo(GameTestHelper helper) {
        var player = player(helper);
        var entry = new EffectsEntry.Mutable(player.registryAccess().lookupOrThrow(AetherIIRegistries.EFFECTS_ENTRY)
                .asHolderIdMap().byIdOrThrow(0));
        player.getAttachedOrCreate(AetherIIDataAttachments.GUIDEBOOK_DISCOVERY).getEffectsEntries().add(entry);
        var packet = new CheckEffectsEntryPacket(entry.getEffect().value());
        checkViewing(helper, player, entry, () -> CheckEffectsEntryPacket.handleServer(packet, player));
    }

    private static void checkViewing(GameTestHelper helper, ServerPlayer player, MutableEntry entry, Runnable send) {
        var type = AetherIIDataAttachments.GUIDEBOOK_DISCOVERY;
        var before = player.getAttachedOrCreate(type);
        var values = entry.getClientValues().values().iterator();
        var visible = values.next();
        var hidden = values.next();
        visible.reveal();
        send.run();
        var after = player.getAttachedOrCreate(type);
        helper.assertTrue(after != before && visible.isViewed() && !hidden.isViewed(), "Wrong discovery update");
        send.run();
        helper.assertTrue(after == player.getAttachedOrCreate(type), "Repeated view resent the whole guidebook");
        helper.succeed();
    }
}
