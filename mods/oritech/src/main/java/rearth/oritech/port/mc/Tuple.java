package rearth.oritech.port.mc;

/** Изменяемая пара из ванили до 26.2 (net.minecraft.util.Tuple); в 26.3 её убрали, Oritech пользуется ей широко. */
public class Tuple<A, B> {
    private A a;
    private B b;

    public Tuple(A a, B b) {
        this.a = a;
        this.b = b;
    }

    public A getA() {
        return a;
    }

    public void setA(A a) {
        this.a = a;
    }

    public B getB() {
        return b;
    }

    public void setB(B b) {
        this.b = b;
    }
}
