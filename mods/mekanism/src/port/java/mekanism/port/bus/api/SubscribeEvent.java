package mekanism.port.bus.api;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubscribeEvent {
    boolean receiveCanceled() default false;
    EventPriority priority() default EventPriority.NORMAL;
}
