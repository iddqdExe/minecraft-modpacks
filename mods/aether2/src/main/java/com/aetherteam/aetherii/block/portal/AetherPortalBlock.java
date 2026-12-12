package com.aetherteam.aetherii.block.portal;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.client.particle.AetherIIParticleTypes;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class AetherPortalBlock extends Block implements Portal {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    protected static final VoxelShape X_AXIS_AABB = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    protected static final VoxelShape Z_AXIS_AABB = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    public AetherPortalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected void entityInside(BlockState state, Level world, BlockPos pos, Entity visitor,
                                InsideBlockEffectApplier effects, boolean moving) {
        if (visitor.canUsePortal(false)) visitor.setAsInsidePortal(this, pos);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel world, Entity visitor) {
        if (!(visitor instanceof Player)) return 0;
        var portal = (Portal) Blocks.NETHER_PORTAL;
        return Math.max(1, portal.getPortalTransitionTime(world, visitor));
    }

    private static BlockUtil.FoundRectangle opening(Level world, BlockPos pos) {
        var surface = world.getBlockState(pos);
        return BlockUtil.getLargestRectangleAround(pos, surface.getValue(AXIS), 21, Direction.Axis.Y, 21,
                cell -> surface == world.getBlockState(cell));
    }

    @Override
    @Nullable
    public TeleportTransition getPortalDestination(ServerLevel source, Entity visitor, BlockPos entrance) {
        var isles = AetherIIDimensions.AETHER_HOLY_ISLES_LEVEL;
        boolean returning = source.dimension() == isles;
        var target = source.getServer().getLevel(returning ? Level.OVERWORLD : isles);
        if (target == null) return null;

        var border = target.getWorldBorder();
        var scale = DimensionType.getTeleportationScale(source.dimensionType(), target.dimensionType());
        var projected = visitor.position().multiply(scale, 1, scale).add(0, returning ? -64 : 64, 0);
        var search = border.clampToBounds(projected.x, projected.y, projected.z);
        var axis = source.getBlockState(entrance).getOptionalValue(AXIS);
        var builder = new AetherPortalForcer(target);
        var existing = builder.findClosestPortalPosition(search, border);
        var exit = existing.map(pos -> opening(target, pos))
                .or(() -> builder.createPortal(search, axis.orElse(Direction.Axis.X), true));
        if (exit.isEmpty()) {
            AetherII.LOGGER.error("Не удалось создать портал Эфира около {}", search);
            return null;
        }
        var ticket = existing.<TeleportTransition.PostTeleportTransition>map(pos -> entity -> entity.placePortalTicket(pos))
                .orElse(TeleportTransition.PLACE_PORTAL_TICKET);
        var relative = axis.map(side -> visitor.getRelativePortalPosition(side, opening(source, entrance)))
                .orElse(new Vec3(0.5, 0, 0));
        return arrive(target, visitor, axis.orElse(Direction.Axis.X), relative, exit.get(),
                AetherPortalForcer.PLAY_PORTAL_SOUND.then(ticket));
    }

    private static TeleportTransition arrive(ServerLevel world, Entity visitor, Direction.Axis from, Vec3 relative,
                                               BlockUtil.FoundRectangle exit, TeleportTransition.PostTeleportTransition after) {
        var across = world.getBlockState(exit.minCorner).getOptionalValue(AXIS).orElse(Direction.Axis.X);
        var size = visitor.getDimensions(visitor.getPose());
        // Сначала размещаем центр сущности в проёме, затем добавляем смещение от плоскости рамки.
        double along = size.width() * 0.5 + (exit.axis1Size - (double) size.width()) * relative.x;
        double above = relative.y * (exit.axis2Size - (double) size.height());
        double normal = 0.5 + relative.z;
        var corner = Vec3.atLowerCornerOf(exit.minCorner);
        var feet = across == Direction.Axis.X ? corner.add(along, above, normal) : corner.add(normal, above, along);
        var safe = AetherPortalShape.findCollisionFreePosition(feet, world, visitor, size);
        var speed = visitor.getDeltaMovement();
        float yaw = visitor.getYRot();
        if (across != from) {
            speed = new Vec3(speed.z, speed.y, -speed.x);
            yaw += 90;
        }
        return new TeleportTransition(world, safe, speed, yaw, visitor.getXRot(), after);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) PortalClientUtil.playAmbientSound(pos);
        boolean alongX = level.getBlockState(pos.west()).is(this) || level.getBlockState(pos.east()).is(this);
        emit(pos, alongX ? Direction.Axis.Z : Direction.Axis.X, random,
                (point, motion) -> level.addParticle(AetherIIParticleTypes.AETHER_PORTAL,
                        point.x, point.y, point.z, motion.x, motion.y, motion.z));
    }

    static void emit(BlockPos pos, Direction.Axis normal, RandomSource rng, java.util.function.BiConsumer<Vec3, Vec3> particle) {
        var base = Vec3.atLowerCornerOf(pos);
        for (int n = 0; n < 4; n++) {
            var point = base.add(rng.nextDouble(), rng.nextDouble(), rng.nextDouble());
            var drift = Vec3.ZERO.offsetRandom(rng, 0.5f);
            int side = rng.nextInt(2) == 0 ? -1 : 1;
            var surface = point.with(normal, base.get(normal) + 0.5 + side * 0.25);
            particle.accept(surface, drift.with(normal, 2 * side * rng.nextFloat()));
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation turn) {
        return turn.rotate(Direction.EAST).getAxis() == Direction.Axis.Z ? state.cycle(AXIS) : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_AXIS_AABB : Z_AXIS_AABB;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader world, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction face, BlockPos other, BlockState neighbor, RandomSource rng) {
        var across = state.getValue(AXIS);
        boolean inFrame = face.getAxis() == across || face.getAxis().isVertical();
        if (inFrame && !neighbor.is(this) && !AetherPortalShape.findAnyShape(world, pos, across).isComplete()) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, world, ticks, pos, face, other, neighbor, rng);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state, boolean data) {
        return ItemStack.EMPTY;
    }
}
