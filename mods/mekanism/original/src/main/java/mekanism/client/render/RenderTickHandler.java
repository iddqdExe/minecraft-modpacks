package mekanism.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import mekanism.client.render.lib.effect.BoltFeatureRenderer;
import mekanism.client.render.lib.effect.BoltFeatureRenderer.BoltRenderState;
import mekanism.client.render.lib.effect.BoltRenderer;
import mekanism.common.Mekanism;
import mekanism.common.item.gear.ItemFlamethrower;
import mekanism.common.lib.effect.BoltEffect;
import mekanism.common.registries.MekanismParticleTypes;
import mekanism.common.util.MekanismUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

public class RenderTickHandler {

    private static BoltRenderer boltRenderer = new BoltRenderer();

    public static void clearQueued() {
        boltRenderer = new BoltRenderer();
    }

    public static void renderBolt(Object renderer, BoltEffect bolt, long gameTime) {
        boltRenderer.update(renderer, bolt, gameTime, MekanismRenderer.getPartialTick());
    }

    public void submitCustomGeometry(LevelRenderContext event) {
        if (boltRenderer.hasBoltsToRender()) {
            LevelRenderState levelState = event.levelState();
            List<BoltRenderState> boltRenderStates = boltRenderer.collectBoltStates(levelState.gameTime, event.levelState().worldPartialTicks);
            if (!boltRenderStates.isEmpty()) {

                PoseStack poseStack = event.poseStack();
                SubmitNodeCollector nodeCollector = event.submitNodeCollector();
                poseStack.pushPose();
                Vec3 cameraPos = levelState.cameraRenderState.pos;
                poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

                PoseStack.Pose pose = poseStack.last().copy();
                for (BoltRenderState state : boltRenderStates) {
                    nodeCollector.submitCustom(SubmitRenderPhases.TRANSLUCENT_CUSTOM_GEOMETRY, new BoltFeatureRenderer.Submit(pose, state));
                }
                poseStack.popPose();
            }
        }
    }

    public void tickEnd(Minecraft minecraft) {
        //Note: We check that the game mode is not null as if it is that means the world is unloading, and we don't actually want to be rendering
        // as our data may be out of date or invalid. For example configs could unload while it is still unloading
        Level world;
        //noinspection ConstantValue
        if (minecraft.player != null && (world = minecraft.player.level()) != null && minecraft.gameMode != null && MekanismRenderer.isRunningNormally()) {
            float partialTicks = MekanismRenderer.getPartialTick();
            for (Player p : world.players()) {
                //Traverse active jetpacks and do animations
                if (Mekanism.playerState.isJetpackOn(p)) {
                    doJetpackRender(minecraft, p, world, partialTicks);
                }

                if (world.getGameTime() % 4 == 0) {
                    //Traverse active scuba masks and do animations
                    if (Mekanism.playerState.isScubaMaskOn(p)) {
                        if (p.isInWater()) {
                            doScubaRender(p, world);
                        }
                    }

                    //Traverse players and do animations for idle flamethrowers
                    if (!p.isSwinging()) {
                        if (p.isUsingItem()) {
                            InteractionHand usedHand = p.getUsedItemHand();
                            if (!(p.getItemInHand(usedHand).getItem() instanceof ItemFlamethrower)) {
                                //If we the used item isn't a flamethrower, grab the other hand's item for checks
                                // if it was an active flamethrower we just skip adding the idle particles
                                tryAddIdleFlamethrowerParticles(minecraft, p, usedHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, partialTicks);
                            }
                        } else if (!tryAddIdleFlamethrowerParticles(minecraft, p, InteractionHand.MAIN_HAND, partialTicks)) {
                            //If the player isn't using an item, try to first add particles for a flamethrower in the main hand
                            // and then add particles for a flamethrower in the offhand if we failed
                            tryAddIdleFlamethrowerParticles(minecraft, p, InteractionHand.OFF_HAND, partialTicks);
                        }
                    }
                }
            }
        }
    }

    private static void doScubaRender(Player p, Level world) {
        Vec3 vec = new Vec3(0.4, 0.4, 0.4).multiply(p.getViewVector(1)).add(0, -0.2, 0);
        Vec3 motion = vec.scale(0.2).add(p.getDeltaMovement());
        Vec3 v = p.getEyePosition().add(vec);
        world.addParticle(MekanismParticleTypes.SCUBA_BUBBLE.get(), v.x, v.y, v.z, motion.x, motion.y + 0.2, motion.z);
    }

    private void doJetpackRender(Minecraft minecraft, Player p, Level world, float partialTicks) {
        Vec3 playerPos = p.getEyePosition();
        //TODO - 1.21: Figure out why this is incorrect for other clients when they are hovering
        Vec3 playerMotion = p.getDeltaMovement();
        float random = (world.getRandom().nextFloat() - 0.5F) * 0.1F;
        //This positioning code is somewhat cursed, but it seems to be mostly working and entity pose code seems cursed in general
        float xAngle;
        float yBodyRot = Mth.rotLerp(partialTicks, p.yBodyRotO, p.yBodyRot);
        float bodyYRot = -yBodyRot * Mth.DEG_TO_RAD;
        double sideZ = -0.54;
        double centerZ = -0.3;
        if (p.isCrouching()) {
            xAngle = 20 * Mth.DEG_TO_RAD;
            playerPos = playerPos.add(0, 0.5, 0);
            centerZ = -0.9;
            sideZ = -0.8;
        } else {
            float swimAmount = p.getSwimAmount(partialTicks);
            if (p.isFallFlying()) {
                float fallFlyingTimeInTicks = p.getFallFlyingTicks() + partialTicks;
                //AvatarRenderSate#fallFlyingScale
                float fallFlyingScale = Math.clamp(fallFlyingTimeInTicks * fallFlyingTimeInTicks / 100.0F, 0.0F, 1.0F);
                if (!p.isAutoSpinAttack()) {
                    xAngle = fallFlyingScale * (-90.0F - p.getXRot()) * Mth.DEG_TO_RAD;
                } else {
                    xAngle = 0;
                }
            } else {
                float targetXRot = p.isInWater() ? -90.0F - p.getXRot() : -90.0F;
                xAngle = Mth.lerp(swimAmount, 0.0F, targetXRot) * Mth.DEG_TO_RAD;
            }
            Vec3 eyeAdjustments;
            if (p.isFallFlying() && (p != minecraft.player || !minecraft.options.getCameraType().isFirstPerson())) {
                eyeAdjustments = new Vec3(0, p.getEyeHeight(Pose.STANDING), 0).xRot(xAngle).yRot(bodyYRot).add(0, 0.5, 0);
            } else {
                eyeAdjustments = new Vec3(0, p.getEyeHeight(), 0).xRot(xAngle).yRot(bodyYRot);
                if (p.isVisuallySwimming()) {
                    eyeAdjustments = eyeAdjustments.add(0, 0.5, 0);
                }
                centerZ = -0.2;
            }
            playerPos = p.position().add(eyeAdjustments);
        }
        Vec3 vLeft = new Vec3(-0.43, -0.55, sideZ).xRot(xAngle).yRot(bodyYRot);
        renderJetpackSmoke(world, playerPos.add(vLeft).add(playerMotion), vLeft.scale(0.2).add(playerMotion).add(vLeft.scale(random)));
        Vec3 vRight = new Vec3(0.43, -0.55, sideZ).xRot(xAngle).yRot(bodyYRot);
        renderJetpackSmoke(world, playerPos.add(vRight).add(playerMotion), vRight.scale(0.2).add(playerMotion).add(vRight.scale(random)));
        Vec3 vCenter = new Vec3((world.getRandom().nextFloat() - 0.5) * 0.4, -0.86, centerZ).xRot(xAngle).yRot(bodyYRot);
        renderJetpackSmoke(world, playerPos.add(vCenter).add(playerMotion), vCenter.scale(0.2).add(playerMotion));
    }

    private static boolean tryAddIdleFlamethrowerParticles(Minecraft minecraft, Player player, InteractionHand hand, float partialTick) {
        if (!ItemFlamethrower.isIdleFlamethrower(player, hand)) {
            return false;
        }
        Vec3 flameVec;
        Entity vehicle = player.getVehicle();
        boolean rightHanded = MekanismUtils.isRightArm(player, hand);
        if (minecraft.player == player && minecraft.options.getCameraType().isFirstPerson()) {
            float angle = 15 * Mth.DEG_TO_RAD;
            flameVec = player.getViewVector(partialTick)
                  .yRot(rightHanded ? -angle : angle)
                  .add(0, player.getEyeHeight() - 0.5, 0);
        } else {
            double flameXCoord = rightHanded ? -0.35 : 0.35;
            double flameYCoord = 0.65;
            double flameZCoord = 1.35;
            if (player.isCrouching()) {
                if (rightHanded) {
                    flameXCoord -= 0.05;
                } else {
                    flameXCoord += 0.05;
                }
                flameYCoord -= 0.7;
                flameZCoord -= 0.4;
            } else if (vehicle != null) {
                flameYCoord += 0.4;
                flameZCoord += 0.1;
            }
            //TODO: Try and figure out how to make it sway with the arm motion. HumanoidModel#setupAnim -> AnimationUtils.bobModelPart
            flameVec = new Vec3(flameXCoord, flameYCoord, flameZCoord).yRot(-player.yBodyRot * Mth.DEG_TO_RAD);
        }
        Vec3 motion = vehicle == null ? player.getDeltaMovement() : vehicle.getDeltaMovement();
        Vec3 flameMotion = new Vec3(motion.x(), player.onGround() || vehicle != null ? 0 : motion.y(), motion.z());
        Vec3 mergedVec = player.position().add(flameVec);
        player.level().addParticle(MekanismParticleTypes.JETPACK_FLAME.get(), mergedVec.x, mergedVec.y, mergedVec.z, flameMotion.x, flameMotion.y, flameMotion.z);
        return true;
    }

    private void renderJetpackSmoke(Level world, Vec3 pos, Vec3 motion) {
        world.addParticle(MekanismParticleTypes.JETPACK_FLAME.get(), pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
        world.addParticle(MekanismParticleTypes.JETPACK_SMOKE.get(), pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
    }
}