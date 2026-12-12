package mekanism.port.fml.common;

import java.lang.annotation.*;
import mekanism.port.api.distmarker.Dist;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface EventBusSubscriber {
    String modid();
    Dist[] value() default {Dist.CLIENT, Dist.DEDICATED_SERVER};
}
