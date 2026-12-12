package mekanism.port.core.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import mekanism.api.gear.ModuleData;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

/** Заявки API на модели модулей. Загрузчик моделей скафандра временно исключён из 3b. */
public final class ModuleModels {
    private static final List<Identifier> resources = new ArrayList<>();
    private static final List<Spec> specs = new ArrayList<>();

    private ModuleModels() {}

    public record Spec(String name, Holder<ModuleData<?>> module, EquipmentSlot slot, Predicate<HumanoidRenderState> active) {}

    public static synchronized void add(Identifier location) { resources.add(location); }
    public static synchronized void add(String name, Holder<ModuleData<?>> module, EquipmentSlot slot,
                                        Predicate<HumanoidRenderState> active) {
        specs.add(new Spec(name, module, slot, active));
    }
    public static synchronized List<Identifier> resources() { return List.copyOf(resources); }
    public static synchronized List<Spec> specs() { return List.copyOf(specs); }
}
