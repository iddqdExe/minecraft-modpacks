package io.github.iddqdexe.modpackscompat.compat;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.RenderPipelines;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Какой программой шейдерпака под Aetherium рисовать пайплайны Create. Повторяет сопоставление, которое Create делает
 * для Iris: каждому пайплайну Create — программа похожего пайплайна игры, и в основном проходе, и в проходе теней.
 * Пайплайны Create берём рефлексией: код Create не копируем и при сборке от него не зависим.
 */
public final class CreateAetheriumPipelines {
	private static final Logger LOGGER = LoggerFactory.getLogger("modpacks_compat");
	private static final String PONDER = "com.zurrtum.create.client.catnip.render.PonderRenderPipelines";
	private static final String CREATE = "com.zurrtum.create.client.foundation.render.AllRenderPipelines";

	/** Одна таблица {@code PipelinePrograms}: значения, отметка о регистрации, кэш промахов, порядок предсборки. */
	public record Table(Map<RenderPipeline, Object> values, Set<RenderPipeline> registered, Set<RenderPipeline> misses,
			List<RenderPipeline> order) {
		/** Как {@code PipelinePrograms.mainChoice}/{@code shadow}: значение, регистрация, сброс кэша промахов. */
		boolean copy(RenderPipeline from, RenderPipeline to) {
			Object value = values.get(from);
			if (value == null) {
				return false;
			}
			values.put(to, value);
			if (registered.add(to)) {
				order.add(to);
				misses.clear();
			}
			return true;
		}
	}

	private CreateAetheriumPipelines() {
	}

	public static void register(Table main, Table shadow) {
		int done = 0;
		int total = 0;
		// Подвижные части (валы, шестерни, ремни) и блоки движущихся конструкций: как сущности.
		for (String name : new String[]{"ENTITY_BLOCK_SOLID", "ENTITY_BLOCK_CUTOUT", "NETHER_ENTITY_BLOCK_SOLID", "NETHER_ENTITY_BLOCK_CUTOUT"}) {
			total++;
			done += copy(main, shadow, PONDER, name, RenderPipelines.ENTITY_CUTOUT_CULL, RenderPipelines.ENTITY_CUTOUT_CULL);
		}
		for (String name : new String[]{"ENTITY_BLOCK_TRANSLUCENT", "NETHER_ENTITY_BLOCK_TRANSLUCENT", "ENTITY_TRANSLUCENT_CULL"}) {
			total++;
			done += copy(main, shadow, PONDER, name, RenderPipelines.ENTITY_TRANSLUCENT_CULL, RenderPipelines.ENTITY_TRANSLUCENT_CULL);
		}
		total++;
		done += copy(main, shadow, PONDER, "ENTITY_TRANSLUCENT", RenderPipelines.ENTITY_TRANSLUCENT, RenderPipelines.ENTITY_TRANSLUCENT);
		// Те же части с освещением блоков (формат вершин BLOCK): как блоки.
		for (String prefix : new String[]{"", "NETHER_"}) {
			total += 3;
			done += copy(main, shadow, PONDER, prefix + "ENTITY_BLOCK_LIGHT_SOLID", RenderPipelines.SOLID_BLOCK, RenderPipelines.SOLID_BLOCK);
			done += copy(main, shadow, PONDER, prefix + "ENTITY_BLOCK_LIGHT_CUTOUT", RenderPipelines.CUTOUT_BLOCK, RenderPipelines.CUTOUT_BLOCK);
			done += copy(main, shadow, PONDER, prefix + "ENTITY_BLOCK_LIGHT_TRANSLUCENT", RenderPipelines.TRANSLUCENT_BLOCK,
					RenderPipelines.TRANSLUCENT_BLOCK);
		}
		total += 4;
		done += copy(main, shadow, CREATE, "CUBE", RenderPipelines.TRANSLUCENT_PARTICLE, RenderPipelines.TRANSLUCENT_PARTICLE);
		// Светящиеся части. У Iris для них gbuffers_block без карты освещения; в Aetherium такого ключа нет, берём
		// программу блоков (как у врат Энда), тень — как у молнии, как в сопоставлении для Iris.
		done += copy(main, shadow, CREATE, "GLOWING", RenderPipelines.END_GATEWAY, RenderPipelines.LIGHTNING);
		done += copy(main, shadow, CREATE, "GLOWING_TRANSLUCENT", RenderPipelines.ENTITY_TRANSLUCENT_CULL, RenderPipelines.LIGHTNING);
		done += copy(main, shadow, CREATE, "ADDITIVE", RenderPipelines.ENTITY_TRANSLUCENT_CULL, RenderPipelines.TRANSLUCENT_BLOCK);
		LOGGER.info("Пайплайны Create сопоставлены с программами Aetherium: {} из {}", done, total);
	}

	/** 1, если пайплайн Create найден и получил программу основного прохода; тень — если она есть у образца. */
	private static int copy(Table main, Table shadow, String owner, String field, RenderPipeline mainFrom, RenderPipeline shadowFrom) {
		RenderPipeline pipeline = pipeline(owner, field);
		if (pipeline == null) {
			return 0;
		}
		boolean copied = main.copy(mainFrom, pipeline);
		shadow.copy(shadowFrom, pipeline);
		if (!copied) {
			LOGGER.warn("У {} нет программы Aetherium, {} не сопоставлен", mainFrom.getLocation(), pipeline.getLocation());
		}
		return copied ? 1 : 0;
	}

	private static RenderPipeline pipeline(String owner, String field) {
		try {
			Object value = Class.forName(owner, true, CreateAetheriumPipelines.class.getClassLoader()).getField(field).get(null);
			if (value instanceof RenderPipeline pipeline) {
				return pipeline;
			}
			LOGGER.warn("{}.{} — не пайплайн: {}", owner, field, value);
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("Не найден пайплайн Create {}.{}", owner, field, e);
		}
		return null;
	}
}
