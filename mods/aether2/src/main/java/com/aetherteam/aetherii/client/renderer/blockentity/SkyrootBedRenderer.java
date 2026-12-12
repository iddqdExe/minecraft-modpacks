package com.aetherteam.aetherii.client.renderer.blockentity;

import java.util.function.BiConsumer;
import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.client.renderer.AetherIIModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.item.DyeColor;
import org.joml.Vector3fc;

import java.util.Arrays;
import java.util.Comparator;
import java.util.function.Consumer;

public class SkyrootBedRenderer {
    public static final Identifier[] DYED_BED_TEXTURES = Arrays.stream(DyeColor.values()).sorted(Comparator.comparingInt(DyeColor::getId)).map((dyeColor) -> Identifier.fromNamespaceAndPath(AetherII.MODID, "textures/entity/bed/skyroot/" + dyeColor.getName() + ".png")).toArray(Identifier[]::new);
    private final Model<Unit> headModel;
    private final Model<Unit> footModel;

    public SkyrootBedRenderer(BlockEntityRendererProvider.Context context) {
        this(context.entityModelSet());
    }

    public SkyrootBedRenderer(EntityModelSet modelSet) {
        this.headModel = new Model.Simple(modelSet.bakeLayer(AetherIIModelLayers.SKYROOT_BED_HEAD), RenderTypes::entityCutout);
        this.footModel = new Model.Simple(modelSet.bakeLayer(AetherIIModelLayers.SKYROOT_BED_FOOT), RenderTypes::entityCutout);
    }

    public static LayerDefinition createHeadLayer() {
        return half(true);
    }

    public static LayerDefinition createFootLayer() {
        return half(false);
    }

    private static LayerDefinition half(boolean head) {
        var mesh = new MeshDefinition();
        int x = head ? 8 : -8;
        int v = head ? 58 : 77;
        var part = CubeListBuilder.create();
        // Размеры и развёртка двух частей из модели Skyroot команды Aether.
        part.texOffs(0, v).addBox(x, -3, -8, 2, 3, 16);
        part.texOffs(92, v).addBox(x + 14, -3, -8, 2, 3, 16);
        part.texOffs(36, v).addBox(x + 2, -3, -8, 12, 3, 16);
        part.texOffs(32, head ? 12 : 34).addBox(x, -9, -8, 16, 6, 16);
        if (head) {
            part.texOffs(46, 4).addBox(x, -13, 6, 16, 4, 2);
            part.texOffs(48, 0).addBox(x + 1, -15, 6, 14, 2, 2);
        }
        mesh.getRoot().addOrReplaceChild(head ? "head" : "foot", part,
                PartPose.offsetAndRotation(x, 16, 9, 1.5708f, 0, -3.1416f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private void both(PoseStack pose, BiConsumer<Model<Unit>, PoseStack> draw) {
        pose.pushPose();
        try {
            pose.translate(1, 9f / 16, -0.5f);
            pose.rotateDegrees(Axis.XP, 90);
            draw.accept(headModel, pose);
            pose.translate(0, -1, 0);
            draw.accept(footModel, pose);
        } finally {
            pose.popPose();
        }
    }

    public void renderInHand(PoseStack pose, SubmitNodeCollector nodes, int light, int overlay, Identifier texture) {
        var layer = RenderTypes.entityCutout(texture);
        both(pose, (model, stack) -> nodes.submitModel(model, Unit.INSTANCE, stack, layer, light, overlay, -1, null, 0));
    }

    public void getExtents(Consumer<Vector3fc> output) {
        both(new PoseStack(), (model, stack) -> model.root().getExtentsForGui(stack, output));
    }
}
