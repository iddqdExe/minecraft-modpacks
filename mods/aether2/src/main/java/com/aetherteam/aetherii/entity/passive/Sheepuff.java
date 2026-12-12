package com.aetherteam.aetherii.entity.passive;

import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.gameevent.GameEvent;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.client.sound.AetherIISoundEvents;
import com.aetherteam.aetherii.entity.AetherIIDataSerializers;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.ai.controller.FallingMoveControl;
import com.aetherteam.aetherii.entity.ai.goal.EatAetherGrassGoal;
import com.aetherteam.aetherii.entity.ai.goal.FallingRandomStrollGoal;
import com.aetherteam.aetherii.entity.ai.navigator.FallPathNavigation;
import com.aetherteam.aetherii.loot.AetherIILoot;
import com.google.common.collect.Maps;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

@SuppressWarnings("deprecation")
public class Sheepuff extends AetherAnimal implements Shearable {
    private static final EntityDataAccessor<SheepuffColor> DATA_WOOL_COLOR_ID = SynchedEntityData.defineId(Sheepuff.class, AetherIIDataSerializers.SHEEPUFF_COLOR);
    private static final EntityDataAccessor<Boolean> DATA_SHEARED_ID = SynchedEntityData.defineId(Sheepuff.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PUFFED_ID = SynchedEntityData.defineId(Sheepuff.class, EntityDataSerializers.BOOLEAN);

    private int eatAnimationTick, amountEaten;
    private EatAetherGrassGoal eatBlockGoal;

    private final FallPathNavigation fallNavigation;
    private final GroundPathNavigation groundNavigation;

    public static int getDecimalColor(SheepuffColor color) {
        return SheepuffColor.DECIMAL_COLOR_BY_SHEEPUFF_COLOR.get(color);
    }

    public Sheepuff(EntityType<? extends Sheepuff> type, Level level) {
        super(type, level);
        this.moveControl = new FallingMoveControl(this);
        this.fallNavigation = new FallPathNavigation(this, level);
        this.groundNavigation = new GroundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.eatBlockGoal = new EatAetherGrassGoal(this);
        List<Goal> priorities = List.of(
                new FloatGoal(this), new PanicGoal(this, 1.25), new BreedGoal(this, 1),
                new TemptGoal(this, 1.1, this::isFood, false), new FollowParentGoal(this, 1.1),
                eatBlockGoal, new FallingRandomStrollGoal(this, 1), new LookAtPlayerGoal(this, Player.class, 6),
                new RandomLookAroundGoal(this));
        for (int i = 0; i < priorities.size(); i++) goalSelector.addGoal(i, priorities.get(i));
    }

    public static AttributeSupplier.Builder createMobAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.23);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WOOL_COLOR_ID, SheepuffColor.WHITE);
        builder.define(DATA_SHEARED_ID, false);
        builder.define(DATA_PUFFED_ID, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData spawnData) {
        this.setColor(getRandomSheepuffColor(this, level, level.getRandom()));
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != EatAetherGrassGoal.EAT_START_EVENT) super.handleEntityEvent(id);
        else eatAnimationTick = 40;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        eatAnimationTick = eatBlockGoal.getEatAnimationTick();
        super.customServerAiStep(level);
    }

    @Override
    public void aiStep() {
        if (eatAnimationTick > 0 && level().isClientSide()) eatAnimationTick--;
        super.aiStep();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getPuffed()) {
            this.checkFallDistanceAccumulation();
            AttributeInstance gravity = this.getAttribute(Attributes.GRAVITY);
            if (gravity != null) {
                double fallSpeed = Math.max(gravity.getValue() * -0.625, -0.05);
                if (this.getDeltaMovement().y() < fallSpeed) {
                    this.setDeltaMovement(this.getDeltaMovement().x, fallSpeed, this.getDeltaMovement().z);
                }
            }
            this.navigation = this.fallNavigation;
        } else {
            this.navigation = this.groundNavigation;
        }
    }

    @Override
    public void jumpFromGround() {
        super.jumpFromGround();
        if (this.getPuffed()) {
            this.push(0.0, 1.8, 0.0);
        }
    }

    @Override
    public void ate() {
        amountEaten++;
        if (isSheared() && amountEaten == 1) {
            setSheared(false);
            amountEaten = 0;
        } else if (!isSheared() && amountEaten >= 2) {
            setPuffed(true);
            amountEaten = 0;
        }
        if (isBaby()) ageUp(60);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.is(ConventionalItemTags.SHEAR_TOOLS)) return clip(player, hand, held);

        var dye = held.get(DataComponents.DYE);
        if (dye != null) {
            var next = SheepuffColor.SHEEPUFF_COLOR_BY_DYE.get(dye);
            if (next != getColor()) {
                player.swing(hand, SwingAnimation.DEFAULT, false);
                if (!player.level().isClientSide()) {
                    setColor(next);
                    held.consume(1, player);
                }
            }
        }
        return super.mobInteract(player, hand);
    }

    private InteractionResult clip(Player player, InteractionHand hand, ItemStack tool) {
        if (!readyForShearing() || !(level() instanceof ServerLevel server)) return InteractionResult.CONSUME;
        shear(server, SoundSource.PLAYERS, tool);
        gameEvent(GameEvent.SHEAR, player);
        tool.hurtAndBreak(1, player, hand.asEquipmentSlot());
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void shear(ServerLevel server, SoundSource category, ItemStack tool) {
        server.playSound(null, this, AetherIISoundEvents.ENTITY_SHEEPUFF_SHEAR, category, 1, 1);
        dropFromShearingLootTable(server, AetherIILoot.SHEARING_SHEEPUFF, tool, (world, stack) -> {
            int left = stack.getCount();
            while (left-- > 0) dropWool(server, stack.copyWithCount(1));
        });
        amountEaten = 0;
        if (getPuffed()) setPuffed(false);
        else setSheared(true);
    }

    private void dropWool(ServerLevel server, ItemStack wool) {
        var drop = spawnAtLocation(server, wool, 1);
        if (drop == null) return;
        var impulse = new net.minecraft.world.phys.Vec3(scatter(), random.nextFloat() * 0.05f, scatter());
        drop.setDeltaMovement(impulse.add(drop.getDeltaMovement()));
    }

    private float scatter() {
        return 0.1f * (random.nextFloat() - random.nextFloat());
    }

    @Override
    public boolean readyForShearing() {
        return !(isBaby() || isSheared()) && isAlive();
    }

    public boolean isSheared() {
        return this.getEntityData().get(DATA_SHEARED_ID);
    }

    public void setSheared(boolean sheared) {
        this.getEntityData().set(DATA_SHEARED_ID, sheared);
    }

    public boolean getPuffed() {
        return this.getEntityData().get(DATA_PUFFED_ID);
    }

    public void setPuffed(boolean flag) {
        this.getEntityData().set(DATA_PUFFED_ID, flag);
    }

    public SheepuffColor getColor() {
        return this.getEntityData().get(DATA_WOOL_COLOR_ID);
    }

    public void setColor(SheepuffColor color) {
        this.getEntityData().set(DATA_WOOL_COLOR_ID, color);
    }

    public static SheepuffColor getRandomSheepuffColor(Sheepuff sheepuff, ServerLevelAccessor level, RandomSource random) {
        var biome = level.getBiome(sheepuff.blockPosition());
        SheepuffColor local;
        if (biome.is(AetherIITags.Biomes.HIGHFIELDS)) local = SheepuffColor.YELLOW;
        else if (biome.is(AetherIITags.Biomes.MAGNETIC)) local = SheepuffColor.LIGHT_BLUE;
        else if (biome.is(AetherIITags.Biomes.ARCTIC)) local = SheepuffColor.BROWN;
        else return SheepuffColor.WHITE;

        int roll = random.nextInt(100);
        if (roll < 5) return SheepuffColor.LIGHT_GRAY;
        if (roll < 10) return SheepuffColor.GRAY;
        if (roll < 15) return SheepuffColor.CYAN;
        if (roll < 18) return local;
        return random.nextInt(500) == 0 ? SheepuffColor.MAGENTA : SheepuffColor.WHITE;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AetherIITags.Items.SHEEPUFF_FOOD);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return AetherIISoundEvents.ENTITY_SHEEPUFF_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AetherIISoundEvents.ENTITY_SHEEPUFF_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return AetherIISoundEvents.ENTITY_SHEEPUFF_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), AetherIISoundEvents.ENTITY_SHEEPUFF_STEP, SoundSource.NEUTRAL, 0.15F, 1.0F);
    }

    @Override
    protected int calculateFallDamage(double fallDistance, float damageMultiplier) {
        return this.getPuffed() ? 0 : super.calculateFallDamage(fallDistance, damageMultiplier);
    }

    @Override
    public int getMaxFallDistance() {
        return !this.onGround() && this.getPuffed() ? 20 : super.getMaxFallDistance();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob entity) {
        var child = AetherIIEntityTypes.SHEEPUFF.create(level, EntitySpawnReason.BREEDING);
        if (child == null) return null;
        var partner = ((Sheepuff) entity).getColor();
        var dye = DyeColor.getMixedColor(level, getColor().getDyeColor(), partner.getDyeColor());
        child.setColor(SheepuffColor.SHEEPUFF_COLOR_BY_DYE.get(dye));
        return child;
    }

    public float getHeadEatPositionScale(float partial) {
        float left = eatAnimationTick - partial;
        if (eatAnimationTick == 0) return 0;
        if (eatAnimationTick >= 4 && eatAnimationTick <= 36) return 1;
        return Math.min(left, 40 - left) * 0.25f;
    }

    public float getHeadEatAngleScale(float partial) {
        if (eatAnimationTick == 0) return getXRot() * Mth.DEG_TO_RAD;
        float lowered = Mth.PI / 5;
        if (eatAnimationTick <= 4 || eatAnimationTick > 36) return lowered;
        float phase = (eatAnimationTick - 4 - partial) * (28.7f / 32);
        return lowered + (7 * Mth.PI / 100) * Mth.sin(phase);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput data) {
        super.addAdditionalSaveData(data);
        data.putInt("Color", getColor().id());
        data.putBoolean("Puffed", getPuffed());
        data.putBoolean("Sheared", isSheared());
    }

    @Override
    public void readAdditionalSaveData(ValueInput data) {
        super.readAdditionalSaveData(data);
        data.getInt("Color").ifPresent(id -> setColor(SheepuffColor.BY_ID.apply(id)));
        setPuffed(data.getBooleanOr("Puffed", false));
        setSheared(data.getBooleanOr("Sheared", false));
    }

    public enum SheepuffColor implements StringRepresentable {
        WHITE(0, 16777215, DyeColor.WHITE, AetherIIBlocks.WHITE_CLOUDWOOL),
        ORANGE(1, 16760199, DyeColor.ORANGE, AetherIIBlocks.ORANGE_CLOUDWOOL),
        MAGENTA(2, 14989818, DyeColor.MAGENTA, AetherIIBlocks.MAGENTA_CLOUDWOOL),
        LIGHT_BLUE(3, 12041207, DyeColor.LIGHT_BLUE, AetherIIBlocks.LIGHT_BLUE_CLOUDWOOL),
        YELLOW(4, 16768903, DyeColor.YELLOW, AetherIIBlocks.YELLOW_CLOUDWOOL),
        LIME(5, 12317344, DyeColor.LIME, AetherIIBlocks.LIME_CLOUDWOOL),
        PINK(6, 16759510, DyeColor.PINK, AetherIIBlocks.PINK_CLOUDWOOL),
        GRAY(7, 8028561, DyeColor.GRAY, AetherIIBlocks.GRAY_CLOUDWOOL),
        LIGHT_GRAY(8, 13947085, DyeColor.LIGHT_GRAY, AetherIIBlocks.LIGHT_GRAY_CLOUDWOOL),
        CYAN(9, 10741468, DyeColor.CYAN, AetherIIBlocks.CYAN_CLOUDWOOL),
        PURPLE(10, 10255815, DyeColor.PURPLE, AetherIIBlocks.PURPLE_CLOUDWOOL),
        BLUE(11, 6846906, DyeColor.BLUE, AetherIIBlocks.BLUE_CLOUDWOOL),
        BROWN(12, 7230555, DyeColor.BROWN, AetherIIBlocks.BROWN_CLOUDWOOL),
        GREEN(13, 8497266, DyeColor.GREEN, AetherIIBlocks.GREEN_CLOUDWOOL),
        RED(14, 11230822, DyeColor.RED, AetherIIBlocks.RED_CLOUDWOOL),
        BLACK(15, 3093053, DyeColor.BLACK, AetherIIBlocks.BLACK_CLOUDWOOL);

        public static final IntFunction<SheepuffColor> BY_ID = ByIdMap.continuous(SheepuffColor::id, SheepuffColor.values(), ByIdMap.OutOfBoundsStrategy.ZERO);
        public static final StringRepresentable.EnumCodec<SheepuffColor> CODEC = StringRepresentable.fromEnum(SheepuffColor::values);
        public static final StreamCodec<ByteBuf, SheepuffColor> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SheepuffColor::id);

        public static final Map<DyeColor, SheepuffColor> SHEEPUFF_COLOR_BY_DYE = Maps.<DyeColor, SheepuffColor>newEnumMap(Arrays.stream(SheepuffColor.values()).collect(Collectors.toMap(color -> color.dyeColor, color -> color)));

        public static final Map<SheepuffColor, Integer> DECIMAL_COLOR_BY_SHEEPUFF_COLOR = Maps.<SheepuffColor, Integer>newEnumMap(Arrays.stream(SheepuffColor.values()).collect(Collectors.toMap(color -> color, color -> color.color)));
        public static final Map<SheepuffColor, DyeColor> DYE_COLOR_BY_SHEEPUFF_COLOR = Maps.<SheepuffColor, DyeColor>newEnumMap(Arrays.stream(SheepuffColor.values()).collect(Collectors.toMap(color -> color, color -> color.dyeColor)));
        public static final Map<SheepuffColor, ItemLike> CLOUDWOOL_BY_SHEEPUFF_COLOR = Maps.<SheepuffColor, ItemLike>newEnumMap(Arrays.stream(SheepuffColor.values()).collect(Collectors.toMap(color -> color, color -> color.wool)));

        private final int id;
        private final int color;
        private final DyeColor dyeColor;
        private final ItemLike wool;

        SheepuffColor(int id, int color, DyeColor dyeColor, ItemLike wool) {
            this.id = id;
            this.color = color;
            this.dyeColor = dyeColor;
            this.wool = wool;
        }

        public int getColor() {
            return this.color;
        }

        public DyeColor getDyeColor() {
            return this.dyeColor;
        }

        public ItemLike getWool() {
            return this.wool;
        }

        public int id() {
            return id;
        }

        @Override
        public String getSerializedName() {
            return this.name();
        }
    }
}
