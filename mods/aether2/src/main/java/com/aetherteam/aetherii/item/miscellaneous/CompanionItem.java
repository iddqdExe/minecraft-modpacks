package com.aetherteam.aetherii.item.miscellaneous;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceKey;
import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.network.packet.serverbound.DiscardCompanionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.aetherteam.aetherii.network.AetherIIPackets;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class CompanionItem extends Item {
    private final EntityType<?> companionType;
    private final SoundEvent sound;

    public CompanionItem(EntityType<?> companionType, SoundEvent sound, Item.Properties properties) {
        super(properties.stacksTo(1));
        this.companionType = companionType;
        this.sound = sound;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        if (interactionTarget.getType() == this.getCompanionType()
                && interactionTarget instanceof OwnableEntity owned && owned.getOwner() instanceof Player owner && owner.getUUID().equals(player.getUUID())
                && ((!interactionTarget.getAttachedOrCreate(AetherIIDataAttachments.COMPANION) && stack.get(AetherIIDataComponents.COMPANION_UUID) == null) || UUIDsMatch(stack, interactionTarget))) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), this.sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            CompoundTag tag = removeCompanion(interactionTarget, player);
            stack.set(AetherIIDataComponents.COMPANION_UUID, interactionTarget.getUUID());
            stack.set(AetherIIDataComponents.COMPANION_NBT, tag);
            player.setItemInHand(usedHand, stack);
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.interactLivingEntity(stack, player, interactionTarget, usedHand);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        UUID companionUUID = stack.get(AetherIIDataComponents.COMPANION_UUID);
        CompoundTag companionNBT = stack.get(AetherIIDataComponents.COMPANION_NBT);

        if (player != null && companionUUID != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), this.sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (companionNBT != null) {
                Vec3 pos = player.position();
                for (Direction direction : Direction.Plane.HORIZONTAL.shuffledCopy(player.getRandom())) {
                    if (level.getBlockState(BlockPos.containing(pos.relative(direction, 1.0F))).isAir()) {
                        pos = pos.relative(direction, 0.5F);
                        break;
                    }
                }
                spawnCompanion(player, pos, companionUUID, companionNBT);
                stack.remove(AetherIIDataComponents.COMPANION_NBT);
                player.setItemInHand(hand, stack);
                return InteractionResult.SUCCESS_SERVER;
            } else {
                Entity companion = level.getEntity(companionUUID);
                if (companion instanceof LivingEntity living) {
                    CompoundTag tag = removeCompanion(living, player);
                    stack.set(AetherIIDataComponents.COMPANION_NBT, tag);
                    player.setItemInHand(hand, stack);
                    return InteractionResult.SUCCESS_SERVER;
                }
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        InteractionHand hand = context.getHand();
        ItemStack stack = context.getItemInHand();
        Direction face = context.getClickedFace();
        BlockPos pos = context.getClickedPos();

        UUID companionUUID = stack.get(AetherIIDataComponents.COMPANION_UUID);
        CompoundTag companionNBT = stack.get(AetherIIDataComponents.COMPANION_NBT);

        if (player != null && companionUUID != null) {
            if (companionNBT != null) {
                Vec3 spawnPos = Vec3.atBottomCenterOf(pos.relative(face));
                if (face.getAxis().isVertical()) {
                    BlockState blockState = level.getBlockState(pos);
                    VoxelShape shape = blockState.getCollisionShape(level, pos);
                    spawnPos = Vec3.atBottomCenterOf(pos).relative(face, shape.isEmpty() ? 0 : shape.bounds().getYsize());
                }
                if (!level.getBlockState(BlockPos.containing(spawnPos)).isSolid()) {
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), this.sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
                    spawnCompanion(player, spawnPos, companionUUID, companionNBT);
                    stack.remove(AetherIIDataComponents.COMPANION_NBT);
                    player.setItemInHand(hand, stack);
                    return InteractionResult.SUCCESS_SERVER;
                }
            }
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        super.appendHoverText(itemStack, context, display, builder, tooltipFlag);
        Player player = null; // TooltipContext doesn't provide player in 26.2
        MutableComponent status = Component.translatable("aether_ii.tooltip.item.companion.status.empty");
        if (itemStack.has(AetherIIDataComponents.COMPANION_NBT)) {
            if (player != null && player.getCooldowns().isOnCooldown(itemStack)) {
                status = Component.translatable("aether_ii.tooltip.item.companion.status.recovering");
            } else {
                status = Component.translatable("aether_ii.tooltip.item.companion.status.stored");
            }
        } else if (itemStack.has(AetherIIDataComponents.COMPANION_UUID)) {
            status = Component.translatable("aether_ii.tooltip.item.companion.status.active");
        }
        MutableComponent combined = Component.translatable("aether_ii.tooltip.item.companion.status", status).withStyle(ChatFormatting.GRAY);
        builder.accept(combined);
    }

    @Override
    public boolean isFoil(ItemStack itemStack) {
        return itemStack.has(AetherIIDataComponents.COMPANION_UUID) && !itemStack.has(AetherIIDataComponents.COMPANION_NBT) || super.isFoil(itemStack);
    }

    public static void companionPostTick(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !(living instanceof OwnableEntity owned)
                || !(owned.getOwner() instanceof Player owner) || !living.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)) {
            return;
        }
        AbstractContainerMenu menu = owner.containerMenu;
        ItemStack matching = getMatchingStack(owner, living);
        if (living.level().isClientSide()) {
            if (owner.isLocalPlayer() && owner.hasInfiniteMaterials() && menu instanceof InventoryMenu && UUIDsMatch(menu.getCarried(), living)) {
                AetherIIPackets.sendToServer(new DiscardCompanionPacket(living.getId(), menu.getCarried().copy()));
            }
            return;
        }
        if (matching.isEmpty()) {
            for (ItemEntity dropped : living.level().getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(2.0))) {
                ItemStack stack = dropped.getItem();
                if (UUIDsMatch(stack, living)) {
                    ItemStack stored = stack.copy();
                    stored.set(AetherIIDataComponents.COMPANION_NBT, removeCompanion(living, owner));
                    dropped.setItem(stored);
                    return;
                }
            }
            living.discard();
        } else if (owner.hasInfiniteMaterials() && !(menu instanceof InventoryMenu) && UUIDsMatch(menu.getCarried(), living)) {
            menu.getCarried().set(AetherIIDataComponents.COMPANION_NBT, removeCompanion(living, owner));
        }
    }

    public static boolean entityChangeDimension(Entity entity, ResourceKey<Level> dimension) {
        if (entity instanceof LivingEntity companion && companion instanceof OwnableEntity owned
                && owned.getOwner() instanceof Player owner && entity.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)) {
            if (isCompanionSeparateFromPlayer(owner, companion)) {
                ItemStack stack = getMatchingStack(owner, companion);
                if (!stack.isEmpty()) {
                    stack.set(AetherIIDataComponents.COMPANION_NBT, removeCompanion(companion, owner));
                }
                return false;
            }
        } else if (entity instanceof Player owner) {
            AbstractContainerMenu menu = owner.containerMenu;
            List<ItemStack> items = new ArrayList<>(menu.getItems());
            items.add(menu.getCarried());
            for (ItemStack stack : items) {
                UUID uuid = stack.get(AetherIIDataComponents.COMPANION_UUID);
                if (uuid != null && owner.level().getEntity(uuid) instanceof LivingEntity companion
                        && companion instanceof OwnableEntity owned && owned.getOwner() == owner
                        && companion.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)
                        && isCompanionSeparateFromPlayer(owner, companion)) {
                    stack.set(AetherIIDataComponents.COMPANION_NBT, removeCompanion(companion, owner));
                }
            }
        }
        return true;
    }

    public static boolean companionDeath(LivingEntity companion, DamageSource source) {
        if (companion instanceof OwnableEntity owned && owned.getOwner() instanceof Player owner
                && companion.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)) {
            ItemStack stack = getMatchingStack(owner, companion);
            if (!stack.isEmpty()) {
                stack.set(AetherIIDataComponents.COMPANION_NBT, removeCompanion(companion, owner));
                owner.getCooldowns().addCooldown(stack, 1000);
                if (companion.level() instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES) && owner instanceof ServerPlayer serverPlayer) {
                    serverPlayer.sendSystemMessage(Component.translatable("death.attack.aether_ii.retreat", companion.getDisplayName()));
                }
            }
            return false;
        }
        return true;
    }

    public static void playerLoggedOut(Player player) {
        InventoryMenu menu = player.inventoryMenu;
        for (ItemStack inventoryStack : menu.getItems()) {
            UUID thisUUID = inventoryStack.get(AetherIIDataComponents.COMPANION_UUID);
            if (thisUUID != null && player.level().getEntity(thisUUID) instanceof LivingEntity companion && companion.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)) {
                CompoundTag tag = removeCompanion(companion, player);
                inventoryStack.set(AetherIIDataComponents.COMPANION_NBT, tag);
            }
        }
    }

    public static void spawnCompanion(Player owner, Vec3 pos, UUID companionUUID, CompoundTag companionNBT) {
        if (owner.level().getEntity(companionUUID) == null) {
            try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(owner.problemPath(), AetherII.LOGGER)) {
                ValueInput value = TagValueInput.create(reporter, owner.registryAccess(), companionNBT);
                EntityType.create(value, owner.level(), new net.minecraft.world.entity.EntitySpawnRequest(EntitySpawnReason.MOB_SUMMONED, false)).ifPresent((entity) -> {
                    if (entity instanceof LivingEntity living && living.getHealth() <= 0) {
                        living.setHealth(living.getMaxHealth());
                        living.removeAllEffects();
                        living.clearFire();
                        living.clearFreeze();
                    }
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.snapTo(pos.x(), pos.y(), pos.z(), 0.0F, 0.0F); //todo this rotation isnt always consistent
                    owner.level().addFreshEntity(entity);
                    entity.setYRot(owner.getViewYRot(1.0F));
                    entity.setAttached(AetherIIDataAttachments.COMPANION, true);
                });
            }
        }
    }

    public static CompoundTag removeCompanion(LivingEntity companion, Player owner) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(companion.problemPath(), AetherII.LOGGER)) {
            TagValueOutput value = TagValueOutput.createWithContext(reporter, companion.registryAccess());
            String id = ((com.aetherteam.aetherii.mixin.mixins.common.accessor.EntityAccessor) companion).aether_ii$getEncodeId();
            if (id != null) {
                value.putString("id", id);
            }
            companion.saveWithoutId(value);
            CompoundTag tag = value.buildResult();
            companion.discard();
            return tag;
        }
    }

    public static boolean isCompanionSeparateFromPlayer(Player owner, Entity companion) {
        return (companion.getFirstPassenger() == null || !companion.getFirstPassenger().getUUID().equals(owner.getUUID()))
                && (companion.getVehicle() == null || !companion.getVehicle().getUUID().equals(owner.getUUID()))
                && (owner.getFirstPassenger() == null || !owner.getFirstPassenger().getUUID().equals(companion.getUUID()))
                && (owner.getVehicle() == null || !owner.getVehicle().getUUID().equals(companion.getUUID()));
    }

    public static ItemStack getMatchingStack(Player player, Entity entity) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carriedStack = menu.getCarried();
        if (UUIDsMatch(carriedStack, entity)) {
            return carriedStack;
        }
        for (ItemStack inventoryStack : menu.getItems()) {
            if (UUIDsMatch(inventoryStack, entity)) {
                return inventoryStack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean UUIDsMatch(ItemStack stack, Entity entity) {
        UUID thisUUID = stack.get(AetherIIDataComponents.COMPANION_UUID);
        if (thisUUID != null) {
            return thisUUID.equals(entity.getUUID());
        }
        return false;
    }

    public EntityType<?> getCompanionType() {
        return this.companionType;
    }
}
