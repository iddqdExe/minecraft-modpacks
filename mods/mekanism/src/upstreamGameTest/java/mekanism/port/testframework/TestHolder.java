package mekanism.port.testframework;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
public @interface TestHolder {
    String description();
}
