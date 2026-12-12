package com.aetherteam.aetherii.client.event.listeners;

import com.aetherteam.aetherii.client.renderer.AetherIIModelLayers;
import com.aetherteam.aetherii.client.renderer.blockentity.SkyrootBedRenderer;
import com.aetherteam.aetherii.client.renderer.entity.layers.SheepuffWoolLayer;
import com.aetherteam.aetherii.client.renderer.entity.model.SheepuffModel;
import com.aetherteam.aetherii.client.renderer.entity.state.SheepuffRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.joml.Vector3f;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class RenderingChecks {
    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    public static void verify(Minecraft mc) {
        fog();
        var submissions = new ArrayList<Object[]>();
        var nodes = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[]{SubmitNodeCollector.class}, (proxy, method, args) -> {
                    if (method.getName().equals("order")) return proxy;
                    if (method.getName().equals("submitModel")) submissions.add(args);
                    return null;
                });
        bed(mc, nodes, submissions);
        submissions.clear();
        wool(mc, nodes, submissions);
    }

    private static void fog() {
        int base = 0xff416280;
        int clear = DimensionClientListener.blend(base, -1, 0.25f, 90, 1, 32, 512, 0, 0);
        int dawn = DimensionClientListener.blend(base, -1, 0.25f, 90, -1, 32, 512, 0, 0);
        check(clear == base && dawn != base, "Направление рассвета");
        int near = DimensionClientListener.blend(base, -1, 0.25f, 90, 1, 3, 512, 0, 0);
        check(near != clear && near == DimensionClientListener.blend(base, -1, 0.25f, 90, -1, 3, 512, 0, 0),
                "Рассвет ближе четырёх чанков");
        int rain = DimensionClientListener.blend(base, -1, 0, 90, 1, 32, 48, 1, 0);
        int storm = DimensionClientListener.blend(base, -1, 0, 90, 1, 32, 48, 1, 1);
        check((near & 255) > (rain & 255) && (rain & 255) > (storm & 255), "Осадки");
    }

    private static void bed(Minecraft mc, SubmitNodeCollector nodes, List<Object[]> calls) {
        var renderer = new SkyrootBedRenderer(mc.getEntityModels());
        var poses = new PoseStack();
        var texture = SkyrootBedRenderer.DYED_BED_TEXTURES[DyeColor.CYAN.getId()];
        check(texture.getPath().endsWith("/cyan.png"), "Цвет кровати");
        renderer.renderInHand(poses, nodes, 23, 41, texture);
        check(calls.size() == 2 && calls.getFirst()[0] != calls.getLast()[0], "Две разные половины");
        for (var args : calls) {
            check(args[3] == RenderTypes.entityCutout(texture) && args[4].equals(23) && args[5].equals(41), "Материал кровати");
        }
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        renderer.getExtents(point -> {
            min.min(point);
            max.max(point);
        });
        var extent = max.sub(min);
        check(Math.abs(extent.x - 1) < 0.001 && Math.abs(extent.z - 2) < 0.001 && extent.y > 0.9f,
                "Габариты кровати " + extent);
    }

    private static void wool(Minecraft mc, SubmitNodeCollector nodes, List<Object[]> calls) {
        var model = new SheepuffModel<SheepuffRenderState>(mc.getEntityModels().bakeLayer(AetherIIModelLayers.SHEEPUFF));
        var layer = new SheepuffWoolLayer(() -> model);
        var state = new SheepuffRenderState();
        state.woolColor = 0xff0a87e0;
        var pose = new PoseStack();
        layer.submit(pose, nodes, 42, state, 0, 0);
        check(calls.size() == 1 && calls.getFirst()[6].equals(state.woolColor), "Окраска шерсти");
        state.isInvisible = true;
        layer.submit(pose, nodes, 42, state, 0, 0);
        check(calls.size() == 1, "Невидимая шерсть");
        state.outlineColor = -1;
        layer.submit(pose, nodes, 42, state, 0, 0);
        var texture = Identifier.parse("aether_ii:textures/entity/mobs/sheepuff/sheepuff_wool.png");
        check(calls.size() == 2 && calls.getLast()[3] == RenderTypes.outline(texture), "Контур шерсти");
        state.isSheared = true;
        layer.submit(pose, nodes, 42, state, 0, 0);
        check(calls.size() == 2, "Контур остриженной шерсти");
    }
}
