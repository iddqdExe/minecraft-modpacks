package io.github.iddqdexe.sbscore.portal.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Optional;

// Обобщённый тип Optional стирается. В сигнатурах нет классов необязательного мода.
@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.block.portal.AetherPortalShape", remap = false)
public interface PortalShapeAccess {
	@Invoker("findEmptyAetherPortalShape")
	static Optional<PortalShapeAccess> sbs$findEmpty(LevelAccessor level, BlockPos inside, Direction.Axis axis) {
		throw new AssertionError();
	}

	@Invoker("createPortalBlocks")
	void sbs$open(LevelAccessor level);

	@Accessor("bottomLeft")
	BlockPos sbs$bottomLeft();

	@Accessor("rightDir")
	Direction sbs$right();

	@Accessor("width")
	int sbs$width();

	@Accessor("height")
	int sbs$height();
}
