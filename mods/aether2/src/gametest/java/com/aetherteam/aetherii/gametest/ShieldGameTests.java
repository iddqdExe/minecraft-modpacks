package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.item.AetherIIItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public class ShieldGameTests {
    @GameTest
    public void shieldOnlySpendsEnduranceOnBlock(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var attacker = helper.spawn(AetherIIEntityTypes.MOA, 2, 1, 2);
        player.setPos(attacker.position().add(0, 0, 2));
        player.setYRot(0);
        player.setYHeadRot(0);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AetherIIItems.ZANITE_SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 8; i++) player.tick();
        helper.assertTrue(player.isBlocking(), "Щит не поднят");
        var state = player.getAttachedOrCreate(AetherIIDataAttachments.DAMAGE_SYSTEM);
        state.setShieldEndurance(100);
        float hp = player.getHealth();
        var hit = player.damageSources().mobAttack(attacker);
        player.hurtServer(helper.getLevel(), hit, 2);
        helper.assertTrue(player.getHealth() < hp, "Удар в спину не прошёл");
        helper.assertTrue(state.getShieldEndurance() == 100, "Удар в спину израсходовал выносливость щита");
        player.setInvulnerableTime(0);
        player.setYRot(180);
        player.setYHeadRot(180);
        hp = player.getHealth();
        player.hurtServer(helper.getLevel(), hit, 2);
        helper.assertTrue(player.getHealth() == hp, "Щит не отразил фронтальный удар");
        helper.assertTrue(state.getShieldEndurance() < 100, "Отбитый удар не израсходовал выносливость");
        helper.succeed();
    }
}
