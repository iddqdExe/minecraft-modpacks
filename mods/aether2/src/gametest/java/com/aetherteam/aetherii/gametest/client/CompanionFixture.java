package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.passive.Aerbunny;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.item.miscellaneous.CompanionItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

record CompanionFixture(UUID id) {
    static CompanionFixture spawn(ServerPlayer player, BlockPos pos) {
        var bunny = new Aerbunny(AetherIIEntityTypes.AERBUNNY, player.level());
        bunny.snapTo(pos, 0, 0);
        bunny.setNoAi(true);
        bunny.tame(player);
        var bell = new ItemStack(AetherIIItems.AERBUNNY_BELL);
        bell.set(AetherIIDataComponents.COMPANION_UUID, bunny.getUUID());
        if (!player.getInventory().add(bell)) throw new AssertionError("Не удалось выдать колокольчик спутника");
        if (!player.level().addFreshEntity(bunny)) throw new AssertionError("Не удалось создать спутника");
        bunny.setAttached(AetherIIDataAttachments.COMPANION, true);
        return new CompanionFixture(bunny.getUUID());
    }

    boolean activeFor(Player player) {
        return player.level().getEntity(id) instanceof Aerbunny bunny && bunny.isAlive() && bunny.getOwner() == player
                && Boolean.TRUE.equals(bunny.getAttached(AetherIIDataAttachments.COMPANION))
                && CompanionItem.isCompanionSeparateFromPlayer(player, bunny)
                && player.getInventory().getNonEquipmentItems().stream()
                .anyMatch(stack -> matches(stack) && !stack.has(AetherIIDataComponents.COMPANION_NBT));
    }

    boolean storedBy(Player player) {
        for (var stack : player.getInventory().getNonEquipmentItems()) {
            if (matches(stack)) {
                var tag = stack.get(AetherIIDataComponents.COMPANION_NBT);
                return tag != null && tag.read("UUID", UUIDUtil.CODEC).filter(id::equals).isPresent();
            }
        }
        return false;
    }

    private boolean matches(ItemStack stack) {
        return stack.is(AetherIIItems.AERBUNNY_BELL) && id.equals(stack.get(AetherIIDataComponents.COMPANION_UUID));
    }
}
