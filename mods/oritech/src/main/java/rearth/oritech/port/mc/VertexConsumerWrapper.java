package rearth.oritech.port.mc;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Замена VertexConsumerWrapper из NeoForge (net.neoforged.neoforge.client.model.pipeline):
 * передаёт все вызовы во вложенный {@link VertexConsumer}. Наследник переопределяет
 * нужные методы и пишет в {@link #parent}.
 */
public abstract class VertexConsumerWrapper implements VertexConsumer {
    protected final VertexConsumer parent;

    protected VertexConsumerWrapper(VertexConsumer parent) {
        this.parent = parent;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        parent.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        parent.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        parent.setColor(color);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        parent.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        parent.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        parent.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        parent.setUv3(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
        parent.setNormal(normalX, normalY, normalZ);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        parent.setLineWidth(width);
        return this;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v,
                          int overlay, int light, float normalX, float normalY, float normalZ) {
        parent.addVertex(x, y, z, color, u, v, overlay, light, normalX, normalY, normalZ);
    }
}
