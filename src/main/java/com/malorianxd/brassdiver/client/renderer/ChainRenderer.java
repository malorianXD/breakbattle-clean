package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.malorianxd.brassdiver.entity.PlayerHarpoonEntity;
import com.malorianxd.brassdiver.util.ChainRenderMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Volume-metal chain links and an oriented 3D hook anchored to world entities. */
final class ChainRenderer {
    private static final ResourceLocation LINK_TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/chain_link.png"
    );
    private static final ResourceLocation HOOK_TEXTURE = new ResourceLocation(
            BrassDiverMod.MOD_ID, "textures/entity/chain_hook.png"
    );

    private static final double LINK_SPACING = 0.30D;
    private static final double LINK_LENGTH_OVERLAP = 1.35D;
    private static final double LINK_RADIUS = 0.105D;
    private static final double LINK_THICKNESS = 0.035D;
    private static final double LINK_DEPTH = 0.050D;
    private static final int LINK_SEGMENTS = 8;
    private static final int MAX_LINKS = 96;
    private static final double EMBEDDED_HOOK_TIP_LENGTH = 0.26D;
    private static final double FLYING_HOOK_TIP_LENGTH = 0.46D;

    private static final Vec3 STEEL = new Vec3(0.42D, 0.48D, 0.50D);
    private static final Vec3 DARK_STEEL = new Vec3(0.30D, 0.35D, 0.37D);
    private static final Vec3 BRASS = new Vec3(0.72D, 0.52D, 0.25D);
    private static final Vec3 BRIGHT_STEEL = new Vec3(0.72D, 0.76D, 0.78D);

    private ChainRenderer() {
    }

    /**
     * Called by BrassDiverRenderer before LivingEntityRenderer applies body
     * rotation, model scale and model translation. The incoming pose contains
     * only the dispatcher's interpolated entity-position translation.
     */
    static void render(BrassDiverEntity diver, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        Entity endpoint = diver.getChainEndpoint();
        if (endpoint == null || endpoint == diver) {
            return;
        }

        Vec3 diverPosition = ChainRenderMath.getDiverPosition(diver, partialTick);
        Vec3 startWorld = ChainRenderMath.getStartWorld(diver, partialTick);
        Vec3 endWorld = ChainRenderMath.getEndWorld(endpoint, partialTick);
        Vec3 vec = endWorld.subtract(startWorld);
        double length = vec.length();
        if (!Double.isFinite(length) || length < 1.0E-4D) {
            return;
        }

        float yaw = ChainRenderMath.getYaw(vec);
        float pitch = ChainRenderMath.getPitch(vec);
        poseStack.pushPose();
        try {
            poseStack.translate(
                    startWorld.x - diverPosition.x,
                    startWorld.y - diverPosition.y,
                    startWorld.z - diverPosition.z
            );
            // Local +Z is the chain axis. Yaw then pitch maps it exactly onto
            // endWorld - startWorld without inheriting the diver's model pose.
            poseStack.mulPose(Vector3f.YP.rotation(yaw));
            poseStack.mulPose(Vector3f.XP.rotation(pitch));
            drawLinks(poseStack, bufferSource, length, packedLight);

            // HarpoonRenderer owns the flying tip. For an attached target, put
            // the hook body one tip-length back so its point is exactly z=length.
            if (diver.isChaining()) {
                Vec3 hookBase = new Vec3(0.0D, 0.0D, length - EMBEDDED_HOOK_TIP_LENGTH);
                renderHook(poseStack, bufferSource, hookBase,
                        new Vec3(0.0D, 0.0D, 1.0D), true, packedLight);
            }
        } finally {
            poseStack.popPose();
        }
    }

    /** Draws the player gun's chain and tip in the projectile renderer's pose. */
    static void render(PlayerHarpoonEntity harpoon, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        Player owner = harpoon.getPlayerOwner();
        if (owner == null) {
            return;
        }
        Entity endpoint = harpoon.getChainEndpoint();
        Vec3 startWorld = ChainRenderMath.getPlayerHarpoonStartWorld(owner, partialTick);
        Vec3 endWorld = ChainRenderMath.getEndWorld(endpoint, partialTick);
        Vec3 projectilePosition = ChainRenderMath.getEntityPosition(harpoon, partialTick);
        Vec3 vector = endWorld.subtract(startWorld);
        double length = vector.length();
        if (!Double.isFinite(length) || length < 1.0E-4D) {
            return;
        }

        poseStack.pushPose();
        try {
            // EntityRenderer has translated to the projectile, not the player.
            poseStack.translate(
                    startWorld.x - projectilePosition.x,
                    startWorld.y - projectilePosition.y,
                    startWorld.z - projectilePosition.z
            );
            poseStack.mulPose(Vector3f.YP.rotation(ChainRenderMath.getYaw(vector)));
            poseStack.mulPose(Vector3f.XP.rotation(ChainRenderMath.getPitch(vector)));
            drawLinks(poseStack, bufferSource, length, packedLight);

            boolean embedded = harpoon.isAttached();
            double tipLength = embedded ? EMBEDDED_HOOK_TIP_LENGTH : FLYING_HOOK_TIP_LENGTH;
            renderHook(poseStack, bufferSource, new Vec3(0.0D, 0.0D, length - tipLength),
                    new Vec3(0.0D, 0.0D, 1.0D), embedded, packedLight);
        } finally {
            poseStack.popPose();
        }
    }

    private static void drawLinks(PoseStack poseStack, MultiBufferSource bufferSource,
                                  double length, int packedLight) {
        if (length < 0.04D) {
            return;
        }
        int links = Mth.clamp(Mth.ceil(length / LINK_SPACING), 1, MAX_LINKS);
        double spacing = length / links;
        // Centers are 0.25–0.30 blocks apart in normal use, while each link
        // is 35% longer than its center spacing: adjacent links overlap.
        double halfLength = spacing * 0.5D * LINK_LENGTH_OVERLAP;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(LINK_TEXTURE));
        Vec3 outOfPlane = new Vec3(0.0D, 1.0D, 0.0D);

        for (int i = 0; i < links; i++) {
            poseStack.pushPose();
            try {
                poseStack.translate(0.0D, 0.0D, (i + 0.5D) * spacing);
                // Alternate every link by exactly 90 degrees around local +Z.
                poseStack.mulPose(Vector3f.ZP.rotation((float) (i * Math.PI * 0.5D)));
                PoseStack.Pose pose = poseStack.last();
                Vec3 color = (i & 1) == 0 ? STEEL : DARK_STEEL;

                // Canonical link: an octagonal solid ring in the local XZ plane.
                // The parent pose has already aligned local +Z with the target.
                for (int segment = 0; segment < LINK_SEGMENTS; segment++) {
                    double a0 = segment * Math.PI * 2.0D / LINK_SEGMENTS;
                    double a1 = (segment + 1) * Math.PI * 2.0D / LINK_SEGMENTS;
                    Vec3 p0 = new Vec3(
                            Math.sin(a0) * LINK_RADIUS, 0.0D, Math.cos(a0) * halfLength
                    );
                    Vec3 p1 = new Vec3(
                            Math.sin(a1) * LINK_RADIUS, 0.0D, Math.cos(a1) * halfLength
                    );
                    drawBeam(consumer, pose, p0, p1, outOfPlane,
                            LINK_THICKNESS, LINK_DEPTH, LINK_THICKNESS * 0.8D, color, packedLight);
                }
            } finally {
                poseStack.popPose();
            }
        }
    }

    /** Draws the brass/steel head in the current pose's coordinate system. */
    static void renderHook(PoseStack poseStack, MultiBufferSource bufferSource, Vec3 position,
                           Vec3 direction, boolean embedded, int packedLight) {
        if (direction.lengthSqr() < 1.0E-8D) {
            return;
        }
        Vec3 forward = direction.normalize();
        Vec3 side = perpendicular(forward);
        Vec3 up = side.cross(forward).normalize();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(HOOK_TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        double shaftFront = embedded ? 0.02D : 0.10D;
        drawBeam(consumer, pose, position.add(forward.scale(-0.32D)),
                position.add(forward.scale(shaftFront)), side,
                0.10D, 0.10D, 0.0D, STEEL, packedLight);
        drawBox(consumer, pose, position.add(forward.scale(-0.18D)),
                forward, side, up, 0.065D, 0.14D, 0.14D, BRASS, packedLight);

        double pointLength = embedded ? EMBEDDED_HOOK_TIP_LENGTH : FLYING_HOOK_TIP_LENGTH;
        Vec3 base = position.add(forward.scale(embedded ? 0.0D : 0.06D));
        Vec3 point = position.add(forward.scale(pointLength));
        drawPyramid(consumer, pose, base, point, side, up,
                embedded ? 0.11D : 0.13D, BRIGHT_STEEL, packedLight);

        // Two solid backward barbs make the head read as a hook from every
        // angle, while remaining aligned to the flight/chain vector.
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 root = position.add(forward.scale(embedded ? 0.0D : 0.05D))
                    .add(side.scale(sign * 0.07D));
            Vec3 barb = position.add(forward.scale(-0.16D))
                    .add(side.scale(sign * 0.24D))
                    .add(up.scale(0.025D));
            drawBeam(consumer, pose, root, barb, up,
                    0.045D, 0.045D, 0.012D, BRASS, packedLight);
            Vec3 barbTip = barb.add(forward.scale(0.10D)).add(side.scale(sign * 0.035D));
            drawBeam(consumer, pose, barb, barbTip, up,
                    0.032D, 0.032D, 0.008D, BRIGHT_STEEL, packedLight);
        }
    }

    private static Vec3 perpendicular(Vec3 direction) {
        Vec3 reference = Math.abs(direction.y) > 0.92D
                ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 result = direction.cross(reference);
        if (result.lengthSqr() < 1.0E-8D) {
            result = direction.cross(new Vec3(0.0D, 0.0D, 1.0D));
        }
        return result.normalize();
    }

    private static void drawBeam(VertexConsumer consumer, PoseStack.Pose pose,
                                 Vec3 start, Vec3 end, Vec3 reference,
                                 double thickness, double depth, double overlap,
                                 Vec3 color, int packedLight) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 1.0E-6D) {
            return;
        }
        Vec3 along = delta.scale(1.0D / length);
        Vec3 out = reference.subtract(along.scale(reference.dot(along)));
        if (out.lengthSqr() < 1.0E-8D) {
            out = perpendicular(along);
        } else {
            out = out.normalize();
        }
        Vec3 across = along.cross(out).normalize();
        Vec3 center = start.add(end).scale(0.5D);
        drawBox(consumer, pose, center, along, across, out,
                length * 0.5D + overlap, thickness * 0.5D, depth * 0.5D, color, packedLight);
    }

    private static void drawBox(VertexConsumer consumer, PoseStack.Pose pose, Vec3 center,
                                Vec3 u, Vec3 v, Vec3 w,
                                double hu, double hv, double hw, Vec3 color, int packedLight) {
        Vec3[] corners = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double su = (i & 1) == 0 ? -1.0D : 1.0D;
            double sv = (i & 2) == 0 ? -1.0D : 1.0D;
            double sw = (i & 4) == 0 ? -1.0D : 1.0D;
            corners[i] = center.add(u.scale(su * hu)).add(v.scale(sv * hv)).add(w.scale(sw * hw));
        }
        drawFace(consumer, pose, corners[0], corners[4], corners[6], corners[2], u.scale(-1.0D), color, packedLight);
        drawFace(consumer, pose, corners[1], corners[3], corners[7], corners[5], u, color, packedLight);
        drawFace(consumer, pose, corners[0], corners[1], corners[5], corners[4], v.scale(-1.0D), color, packedLight);
        drawFace(consumer, pose, corners[2], corners[6], corners[7], corners[3], v, color, packedLight);
        drawFace(consumer, pose, corners[0], corners[2], corners[3], corners[1], w.scale(-1.0D), color, packedLight);
        drawFace(consumer, pose, corners[4], corners[5], corners[7], corners[6], w, color, packedLight);
    }

    private static void drawPyramid(VertexConsumer consumer, PoseStack.Pose pose,
                                    Vec3 base, Vec3 point, Vec3 side, Vec3 up,
                                    double radius, Vec3 color, int packedLight) {
        Vec3 b0 = base.add(side.scale(-radius)).add(up.scale(-radius));
        Vec3 b1 = base.add(side.scale(radius)).add(up.scale(-radius));
        Vec3 b2 = base.add(side.scale(radius)).add(up.scale(radius));
        Vec3 b3 = base.add(side.scale(-radius)).add(up.scale(radius));
        drawFace(consumer, pose, b0, b3, b2, b1, point.subtract(base).normalize().scale(-1.0D), color, packedLight);
        drawTriangle(consumer, pose, b0, b1, point, base, color, packedLight);
        drawTriangle(consumer, pose, b1, b2, point, base, color, packedLight);
        drawTriangle(consumer, pose, b2, b3, point, base, color, packedLight);
        drawTriangle(consumer, pose, b3, b0, point, base, color, packedLight);
    }

    private static void drawTriangle(VertexConsumer consumer, PoseStack.Pose pose,
                                     Vec3 a, Vec3 b, Vec3 c, Vec3 inside,
                                     Vec3 color, int packedLight) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        if (normal.lengthSqr() < 1.0E-8D) {
            return;
        }
        normal = normal.normalize();
        Vec3 outward = a.add(b).add(c).scale(1.0D / 3.0D).subtract(inside);
        if (normal.dot(outward) < 0.0D) {
            normal = normal.scale(-1.0D);
        }
        vertex(consumer, pose, a, 0.0F, 0.0F, normal, color, packedLight);
        vertex(consumer, pose, b, 0.0F, 1.0F, normal, color, packedLight);
        vertex(consumer, pose, c, 1.0F, 1.0F, normal, color, packedLight);
    }

    private static void drawFace(VertexConsumer consumer, PoseStack.Pose pose,
                                 Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 normal,
                                 Vec3 color, int packedLight) {
        vertex(consumer, pose, a, 0.0F, 0.0F, normal, color, packedLight);
        vertex(consumer, pose, b, 0.0F, 1.0F, normal, color, packedLight);
        vertex(consumer, pose, c, 1.0F, 1.0F, normal, color, packedLight);
        vertex(consumer, pose, d, 1.0F, 0.0F, normal, color, packedLight);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 position,
                               float u, float v, Vec3 normal, Vec3 color, int packedLight) {
        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        consumer.vertex(matrix, (float) position.x, (float) position.y, (float) position.z)
                .color((float) color.x, (float) color.y, (float) color.z, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normalMatrix, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
    }
}
