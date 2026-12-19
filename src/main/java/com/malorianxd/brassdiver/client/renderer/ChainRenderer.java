package com.malorianxd.brassdiver.client.renderer;

import com.malorianxd.brassdiver.BrassDiverMod;
import com.malorianxd.brassdiver.client.model.BrassDiverModel;
import com.malorianxd.brassdiver.entity.BrassDiverEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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

    private static final Vec3 STEEL = new Vec3(0.42D, 0.48D, 0.50D);
    private static final Vec3 DARK_STEEL = new Vec3(0.30D, 0.35D, 0.37D);
    private static final Vec3 BRASS = new Vec3(0.72D, 0.52D, 0.25D);
    private static final Vec3 BRIGHT_STEEL = new Vec3(0.72D, 0.76D, 0.78D);

    private ChainRenderer() {
    }

    /**
     * Called from a RenderLayer, while the pose stack still contains the
     * LivingEntityRenderer model transform. The endpoint is transformed back
     * into that same model-parent space, so the chain follows the animated
     * right_elbow/harpoon spool instead of a view-dependent approximation.
     */
    static void render(BrassDiverEntity diver, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, BrassDiverModel model,
                       Vec3 diverPosition, Vec3 renderOffset, int packedLight) {
        Entity endpoint = diver.getChainEndpoint();
        if (endpoint == null || endpoint == diver) {
            return;
        }

        Vec3 start = model.getHarpoonAnchor();
        boolean attachedToLivingTarget = diver.isChaining() && endpoint instanceof LivingEntity;
        // Once connected, both the last link and the embedded hook terminate at
        // the interpolated world-space chest point on the actual target.
        Vec3 endWorld = HarpoonRenderer.getEndpointPosition(
                endpoint, partialTick, attachedToLivingTarget
        );

        // The dispatcher translation cancels algebraically when the endpoint is
        // made relative to the diver. Only the inverse linear part of the pose
        // is needed, so no external viewpoint or look vector participates.
        Vec3 endRelative = endWorld.subtract(diverPosition).subtract(renderOffset);
        Matrix4f inverseLinear = poseStack.last().pose().copy();
        if (!inverseLinear.invert()) {
            return;
        }
        inverseLinear.m03 = 0.0F;
        inverseLinear.m13 = 0.0F;
        inverseLinear.m23 = 0.0F;
        Vector4f endVector = new Vector4f(
                (float) endRelative.x, (float) endRelative.y, (float) endRelative.z, 1.0F
        );
        endVector.transform(inverseLinear);
        endVector.perspectiveDivide();
        Vec3 end = new Vec3(endVector.x(), endVector.y(), endVector.z());
        if (!Double.isFinite(end.x) || !Double.isFinite(end.y) || !Double.isFinite(end.z)) {
            return;
        }

        Vec3 delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 1.0E-4D) {
            return;
        }
        Vec3 direction = delta.scale(1.0D / distance);

        // The target's own depth hides the inserted portion. The final link
        // reaches the chest point without extending through to the far side.
        drawLinks(poseStack, bufferSource, start, end, packedLight);

        // The flying projectile owns its tip in HarpoonRenderer. Once attached,
        // place the hook body one tip-length back so its point is exactly `end`.
        if (diver.isChaining()) {
            Vec3 hookBase = end.subtract(direction.scale(EMBEDDED_HOOK_TIP_LENGTH));
            renderHook(poseStack, bufferSource, hookBase, direction, true, packedLight);
        }
    }

    private static void drawLinks(PoseStack poseStack, MultiBufferSource bufferSource,
                                  Vec3 start, Vec3 end, int packedLight) {
        Vec3 delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 0.04D) {
            return;
        }
        Vec3 direction = delta.scale(1.0D / distance);
        Vec3 side = perpendicular(direction);
        Vec3 up = side.cross(direction).normalize();
        int links = Mth.clamp(Mth.ceil(distance / LINK_SPACING), 1, MAX_LINKS);
        double spacing = distance / links;
        // Centers are 0.25–0.30 blocks apart in normal use, while each link
        // is 35% longer than its center spacing: adjacent links overlap.
        double halfLength = spacing * 0.5D * LINK_LENGTH_OVERLAP;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(LINK_TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        for (int i = 0; i < links; i++) {
            Vec3 center = start.add(delta.scale((i + 0.5D) / links));
            // Exact quarter-turn alternation around the longitudinal axis.
            double roll = i * Math.PI * 0.5D;
            Vec3 axis = side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))).normalize();
            Vec3 outOfPlane = direction.cross(axis).normalize();
            Vec3 color = (i & 1) == 0 ? STEEL : DARK_STEEL;

            // Eight solid beams form an octagonal metal ring. This is real 3D
            // geometry, not a textured quad with a transparent donut center.
            for (int segment = 0; segment < LINK_SEGMENTS; segment++) {
                double a0 = segment * Math.PI * 2.0D / LINK_SEGMENTS;
                double a1 = (segment + 1) * Math.PI * 2.0D / LINK_SEGMENTS;
                Vec3 p0 = center.add(direction.scale(Math.cos(a0) * halfLength))
                        .add(axis.scale(Math.sin(a0) * LINK_RADIUS));
                Vec3 p1 = center.add(direction.scale(Math.cos(a1) * halfLength))
                        .add(axis.scale(Math.sin(a1) * LINK_RADIUS));
                drawBeam(consumer, pose, p0, p1, outOfPlane,
                        LINK_THICKNESS, LINK_DEPTH, LINK_THICKNESS * 0.8D, color, packedLight);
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

        double pointLength = embedded ? EMBEDDED_HOOK_TIP_LENGTH : 0.46D;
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
