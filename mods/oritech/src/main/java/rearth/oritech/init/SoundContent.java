package rearth.oritech.init;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import rearth.oritech.port.neo.registries.DeferredRegister;
import rearth.oritech.Oritech;

public class SoundContent {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Oritech.MOD_ID);

    // public static final Holder<SoundEvent> CABLE_MOVING = SOUND_EVENTS.register("cable_moving", () -> SoundEvent.createVariableRangeEvent(SOUND_EVENTS.id("cable_moving")));
    public static final Holder<SoundEvent> CABLE_MOVING = SOUND_EVENTS.register("cable_moving", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> SERVO_NOISES = SOUND_EVENTS.register("servo_noises", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> MECHANICAL_CLICK = SOUND_EVENTS.register("mechanical_click", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> WELDING1 = SOUND_EVENTS.register("welding1", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> WELDING2 = SOUND_EVENTS.register("welding2", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> SAW_WORKING = SOUND_EVENTS.register("saw_working", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> DYNAMO = SOUND_EVENTS.register("dynamo", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> FURNACE_BURN = SOUND_EVENTS.register("furnace_burn", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> GRINDER_WORKING = SOUND_EVENTS.register("grinder_working", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> LAVA_BUBBLES = SOUND_EVENTS.register("lava_bubbles", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> LIQUID_FLOW = SOUND_EVENTS.register("liquid_flow", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> QUADCOPTER_FLYING = SOUND_EVENTS.register("quadcopter_flying", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> QUADCOPTER_TAKEOFF = SOUND_EVENTS.register("quadcopter_takeoff", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> SIZZLING_SOUND = SOUND_EVENTS.register("sizzling_sound", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> SQUISH = SOUND_EVENTS.register("squish", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> PRESS = SOUND_EVENTS.register("press", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> PARTICLE_MOVING = SOUND_EVENTS.register("particle_moving", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> SHORT_SERVO = SOUND_EVENTS.register("short_servo", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> WRENCH_TURN = SOUND_EVENTS.register("wrench_turn", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> REACTOR = SOUND_EVENTS.register("reactor", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> REACTOR_LOADING = SOUND_EVENTS.register("reactor_loading", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> REACTOR_WARNING = SOUND_EVENTS.register("reactor_warning", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> MANHATTAN_MODULE_EXPLOSION = SOUND_EVENTS.register("manhattan_module_explosion", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> ELECTRIC_SHOCK = SOUND_EVENTS.register("electric_shock", SoundEvent::createVariableRangeEvent).getDelegate();
    public static final Holder<SoundEvent> BEDROCK_EXTRACTOR = SOUND_EVENTS.register("bedrock_extractor", SoundEvent::createVariableRangeEvent).getDelegate();

}
