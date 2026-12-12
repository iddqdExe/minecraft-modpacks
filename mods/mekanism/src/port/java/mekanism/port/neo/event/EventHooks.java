package mekanism.port.neo.event;

import mekanism.port.bus.api.ICancellableEvent;
import mekanism.port.bus.api.Event;
import mekanism.port.neo.common.NeoForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Точки отмены собственных действий Mekanism, для которых в Fabric нет общих событий. */
public final class EventHooks {
    private EventHooks() {}

    public abstract static class Action extends Event implements ICancellableEvent {
        private boolean canceled;
        public boolean isCanceled() { return canceled; }
        public void setCanceled(boolean value) { canceled = value; }
    }

    public static final class ProjectileImpact extends Action {
        public final Projectile projectile;
        public final HitResult hit;
        private ProjectileImpact(Projectile projectile, HitResult hit) {
            this.projectile = projectile;
            this.hit = hit;
        }
    }

    public static final class BlockPlace extends Action {
        public final Level level;
        public final @Nullable Entity shooter;
        public final BlockPos pos;
        public final Direction side;
        public final BlockState newState;
        private BlockPlace(Level level, @Nullable Entity shooter, BlockPos pos, Direction side, BlockState newState) {
            this.level = level;
            this.shooter = shooter;
            this.pos = pos.immutable();
            this.side = side;
            this.newState = newState;
        }
    }

    public static final class StruckByLightning extends Action {
        public final Entity entity;
        public final LightningBolt lightning;
        private StruckByLightning(Entity entity, LightningBolt lightning) {
            this.entity = entity;
            this.lightning = lightning;
        }
    }

    public static final class ExplosionStart extends Action {
        public final ServerLevel level;
        public final Explosion explosion;
        private ExplosionStart(ServerLevel level, Explosion explosion) {
            this.level = level;
            this.explosion = explosion;
        }
    }

    public static boolean onProjectileImpact(Projectile projectile, HitResult hit) {
        return NeoForge.EVENT_BUS.post(new ProjectileImpact(projectile, hit)).isCanceled();
    }

    public static boolean onBlockPlace(Level level, @Nullable Entity shooter, BlockPos pos, Direction side, BlockState state) {
        return shooter != null && !level.mayInteract(shooter, pos) ||
                NeoForge.EVENT_BUS.post(new BlockPlace(level, shooter, pos, side, state)).isCanceled();
    }

    public static boolean onEntityStruckByLightning(Entity entity, LightningBolt lightning) {
        return NeoForge.EVENT_BUS.post(new StruckByLightning(entity, lightning)).isCanceled();
    }

    public static boolean onExplosionStart(ServerLevel level, Explosion explosion) {
        return NeoForge.EVENT_BUS.post(new ExplosionStart(level, explosion)).isCanceled();
    }
}
