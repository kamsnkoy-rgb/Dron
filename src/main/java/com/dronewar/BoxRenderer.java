package com.dronewar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class BoxRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation WHITE = new ResourceLocation(DroneWar.ID, "textures/entity/white.png");

    // x, y, z, ширина, высота, длина, цвет
    private static final float[][] SHAHED = {
        {0,.3f,0, .3f,.3f,2.2f, 0xB8B8A8}, {0,.3f,1.2f, .2f,.2f,.25f, 0x333333},
        {0,.3f,-.85f, 2.4f,.06f,.3f, 0x9C9C8E}, {0,.3f,-.55f, 1.9f,.07f,.3f, 0xB0B0A0},
        {0,.3f,-.25f, 1.4f,.06f,.3f, 0x9C9C8E}, {0,.3f,.05f, .9f,.07f,.3f, 0xB0B0A0},
        {1.2f,.45f,-.85f, .06f,.36f,.32f, 0x6E6E62}, {-1.2f,.45f,-.85f, .06f,.36f,.32f, 0x6E6E62}};
    private static final float[][] REAPER = {
        {0,.4f,.1f, .34f,.34f,2.2f, 0x8C939A}, {0,.45f,1.3f, .44f,.44f,.45f, 0xA3AAB1}, {0,.14f,1.2f, .24f,.2f,.24f, 0x15181C},
        {0,.45f,0, 3.8f,.07f,.42f, 0x7B828A}, {0,.45f,-.85f, 1.3f,.06f,.3f, 0x7B828A},
        {.45f,.72f,-.85f, .06f,.5f,.32f, 0x666D75}, {-.45f,.72f,-.85f, .06f,.5f,.32f, 0x666D75},
        {.7f,.24f,.05f, .12f,.12f,.75f, 0xE6E6E6}, {-.7f,.24f,.05f, .12f,.12f,.75f, 0xE6E6E6},
        {.7f,.24f,.48f, .12f,.12f,.12f, 0xCC2222}, {-.7f,.24f,.48f, .12f,.12f,.12f, 0xCC2222},
        {1.2f,.22f,0, .18f,.18f,.45f, 0x3D4A2A}, {-1.2f,.22f,0, .18f,.18f,.45f, 0x3D4A2A}};
    private static final float[][] QUAD = {
        {0,.3f,0, .5f,.2f,.6f, 0x2B2B2B}, {0,.43f,0, .3f,.06f,.36f, 0x4A4F57},
        {0,.32f,0, 1.4f,.07f,.1f, 0x1E1E1E}, {0,.32f,0, .1f,.08f,1.4f, 0x1E1E1E},
        {0,.24f,.33f, .16f,.14f,.1f, 0x3FA9F5}, {0,.1f,0, .18f,.18f,.34f, 0x4B5D2A},
        {.7f,.37f,0, .14f,.14f,.14f, 0x555555}, {-.7f,.37f,0, .14f,.14f,.14f, 0x555555},
        {0,.37f,.7f, .14f,.14f,.14f, 0xCC2222}, {0,.37f,-.7f, .14f,.14f,.14f, 0x22CC44}};
    private static final float[][] TRUCK = {
        {0,.65f,0, 1.5f,.35f,3f, 0x4B5A32}, {0,1.25f,1f, 1.5f,.85f,.95f, 0x56683A}, {0,1.4f,1.49f, 1.3f,.35f,.04f, 0x7FB4D6},
        {.73f,.97f,-.65f, .08f,.3f,1.7f, 0x3F4C2A}, {-.73f,.97f,-.65f, .08f,.3f,1.7f, 0x3F4C2A}, {0,.97f,-1.47f, 1.5f,.3f,.08f, 0x3F4C2A},
        {.5f,.85f,1.51f, .22f,.14f,.04f, 0xFFE98A}, {-.5f,.85f,1.51f, .22f,.14f,.04f, 0xFFE98A}};
    private static final float[][] MOUNT = {{0,1.05f,0, .55f,.45f,.55f, 0x3A4528}, {0,1.3f,0, .9f,.12f,.9f, 0x2F3822}};
    private static final float[][] GUNS = {
        {.38f,0,.75f, .09f,.09f,1.5f, 0x202020}, {-.38f,0,.75f, .09f,.09f,1.5f, 0x202020},
        {.38f,0,.05f, .2f,.22f,.55f, 0x3C3C3C}, {-.38f,0,.05f, .2f,.22f,.55f, 0x3C3C3C},
        {.38f,0,1.52f, .14f,.14f,.12f, 0x111111}, {-.38f,0,1.52f, .14f,.14f,.12f, 0x111111},
        {0,-.15f,0, .9f,.08f,.15f, 0x333333},
        {.6f,-.08f,0, .2f,.26f,.34f, 0x5B6B34}, {-.6f,-.08f,0, .2f,.26f,.34f, 0x5B6B34}};
    private static final int[][] FACES = {{0,1,5,4, 0,-1,0}, {2,6,7,3, 0,1,0}, {0,2,3,1, 0,0,-1},
        {4,5,7,6, 0,0,1}, {0,4,6,2, -1,0,0}, {1,3,7,5, 1,0,0}};

    public BoxRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public ResourceLocation getTextureLocation(T e) { return WHITE; }

    @Override public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        float age = e.tickCount + pt;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        if (e instanceof Drone d) {
            if (d.type() == 0) {
                boxes(ps, vc, light, SHAHED);
                spin(ps, vc, light, 0, .3f, -1.14f, Axis.ZP, age * 60, .7f, .07f, .03f);
            } else if (d.type() == 1) {
                boxes(ps, vc, light, REAPER);
                spin(ps, vc, light, 0, .4f, -1.04f, Axis.ZP, age * 60, .9f, .08f, .03f);
            } else {
                boxes(ps, vc, light, QUAD);
                for (int i = 0; i < 4; i++) {
                    float x = i < 2 ? (i == 0 ? .7f : -.7f) : 0, z = i >= 2 ? (i == 2 ? .7f : -.7f) : 0;
                    spin(ps, vc, light, x, .47f, z, Axis.YP, age * 70 + i * 45, .6f, .02f, .07f);
                }
            }
        } else if (e instanceof AirDefense a) {
            boxes(ps, vc, light, TRUCK);
            for (float z : new float[]{1f, -.35f, -1.1f})
                for (int s = -1; s <= 1; s += 2) {
                    box(ps, vc, light, s * .82f, .35f, z, .28f, .7f, .62f, 0x161616);
                    box(ps, vc, light, s * .97f, .35f, z, .04f, .28f, .26f, 0x8A8F7A);
                }
            float aim = yaw, pitch = 0;
            if (a.getFirstPassenger() instanceof LivingEntity r) {
                aim = Mth.rotLerp(pt, r.yHeadRotO, r.yHeadRot);
                pitch = Mth.lerp(pt, r.xRotO, r.getXRot());
            }
            ps.mulPose(Axis.YP.rotationDegrees(-Mth.wrapDegrees(aim - yaw)));
            boxes(ps, vc, light, MOUNT);
            ps.translate(0, 1.6, 0);
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            boxes(ps, vc, light, GUNS);
        } else if (e instanceof Shell s) {
            if (s.kind() == 0) {
                ps.mulPose(Axis.XP.rotationDegrees(age * 25));
                ps.mulPose(Axis.ZP.rotationDegrees(age * 17));
                box(ps, vc, light, 0, 0, 0, .4f, .08f, .22f, s.color());
            } else if (s.kind() == 1) {
                box(ps, vc, light, 0, .2f, 0, .22f, .5f, .22f, s.color());
                box(ps, vc, light, 0, .5f, 0, .36f, .12f, .04f, 0x222222);
            } else {
                Vec3 v = s.getDeltaMovement();
                ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(v.x, v.z))));
                ps.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)))));
                box(ps, vc, light, 0, .1f, 0, .12f, .12f, .7f, s.color());
                box(ps, vc, light, 0, .1f, .4f, .12f, .12f, .12f, 0xCC2222);
            }
        }
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    private void spin(PoseStack ps, VertexConsumer vc, int light, float x, float y, float z, Axis axis, float angle, float w, float h, float d) {
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(axis.rotationDegrees(angle));
        box(ps, vc, light, 0, 0, 0, w, h, d, 0x222222);
        ps.popPose();
    }

    private void boxes(PoseStack ps, VertexConsumer vc, int light, float[][] list) {
        for (float[] b : list) box(ps, vc, light, b[0], b[1], b[2], b[3], b[4], b[5], (int) b[6]);
    }

    private void box(PoseStack ps, VertexConsumer vc, int light, float x, float y, float z, float w, float h, float d, int c) {
        var pose = ps.last();
        for (int[] f : FACES)
            for (int i = 0; i < 4; i++) {
                int n = f[i];
                vc.vertex(pose.pose(), x + ((n & 1) == 0 ? -w : w) / 2, y + ((n & 2) == 0 ? -h : h) / 2, z + ((n & 4) == 0 ? -d : d) / 2)
                  .color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).uv(0, 0)
                  .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                  .normal(pose.normal(), f[4], f[5], f[6]).endVertex();
            }
    }
}
