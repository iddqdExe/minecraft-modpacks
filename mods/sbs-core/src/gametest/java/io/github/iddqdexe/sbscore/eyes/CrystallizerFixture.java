package io.github.iddqdexe.sbscore.eyes;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Только для -PeyesStandIns=mekanism. Имитирует запись выходного слота, без рецептов и механики порта.
public final class CrystallizerFixture implements ModInitializer {
	private static BlockEntityType<Tank> type;

	@Override
	public void onInitialize() {
		if (!FabricLoader.getInstance().getModContainer("sbs_eyes_test").orElseThrow()
				.getMetadata().getProvides().contains("mekanism")) return;
		var id = Identifier.parse("mekanism:chemical_crystallizer");
		var block = Registry.register(BuiltInRegistries.BLOCK, id, new Machine(id));
		type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
				FabricBlockEntityTypeBuilder.create(Tank::new, block).build());
	}

	private static final class Machine extends Block implements EntityBlock {
		Machine(Identifier id) {
			super(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)));
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new Tank(pos, state);
		}
	}

	private static final class Tank extends BlockEntity {
		private List<CompoundTag> items = List.of();

		Tank(BlockPos pos, BlockState state) {
			super(CrystallizerFixture.type, pos, state);
		}

		@Override
		protected void loadAdditional(ValueInput input) {
			items = input.read("items", CompoundTag.CODEC.listOf()).orElse(List.of());
		}

		@Override
		protected void saveAdditional(ValueOutput output) {
			output.store("items", CompoundTag.CODEC.listOf(), items);
		}
	}
}
