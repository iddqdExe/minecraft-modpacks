package mekanism.port.testframework;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
public @interface ForEachTest {
    String groups();
}
