package com.malorianxd.breakbattle.client.mixin;

import com.malorianxd.breakbattle.client.ClientBattleState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void breakbattle$animate(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                     float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        int pose = ClientBattleState.poseFor(entity);
        if (pose < 0) return;
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float beat = ageInTicks * 0.32F;
        model.head.xRot = headPitch * ((float) Math.PI / 180F);
        model.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        model.head.zRot = 0.0F;
        model.body.xRot = model.body.yRot = model.body.zRot = 0.0F;
        model.leftArm.xRot = model.leftArm.yRot = model.leftArm.zRot = 0.0F;
        model.rightArm.xRot = model.rightArm.yRot = model.rightArm.zRot = 0.0F;
        model.leftLeg.xRot = model.leftLeg.yRot = model.leftLeg.zRot = 0.0F;
        model.rightLeg.xRot = model.rightLeg.yRot = model.rightLeg.zRot = 0.0F;
        switch (pose) {
            case 0 -> {
                float bounce = (float) Math.sin(beat) * 0.12F;
                model.body.xRot = bounce;
                model.head.xRot += (float) Math.sin(beat * 2) * 0.08F;
                model.leftArm.xRot = -0.18F + (float) Math.sin(beat) * 0.3F;
                model.rightArm.xRot = -0.18F - (float) Math.sin(beat) * 0.3F;
                model.leftArm.zRot = 0.12F; model.rightArm.zRot = -0.12F;
                model.leftLeg.xRot = (float) Math.sin(beat) * 0.18F;
                model.rightLeg.xRot = -(float) Math.sin(beat) * 0.18F;
            }
            case 1 -> {
                float step = (float) Math.sin(beat * 1.5F);
                model.body.yRot = step * 0.22F;
                model.body.xRot = -0.12F;
                model.leftArm.xRot = -0.9F + step * 0.28F;
                model.rightArm.xRot = -0.9F - step * 0.28F;
                model.leftArm.zRot = 0.28F; model.rightArm.zRot = -0.28F;
                model.leftLeg.xRot = step * 0.55F;
                model.rightLeg.xRot = -step * 0.55F;
                model.leftLeg.yRot = -0.12F; model.rightLeg.yRot = 0.12F;
            }
            case 2 -> {
                float cycle = beat * 1.8F;
                model.body.xRot = 0.55F + (float) Math.sin(cycle) * 0.12F;
                model.body.yRot = 0.24F;
                model.head.xRot = -0.35F;
                model.leftArm.xRot = -1.35F; model.rightArm.xRot = -1.1F;
                model.leftArm.zRot = 0.55F; model.rightArm.zRot = -0.45F;
                model.leftLeg.xRot = 0.35F + (float) Math.sin(cycle) * 0.8F;
                model.rightLeg.xRot = -0.65F - (float) Math.sin(cycle) * 0.8F;
                model.leftLeg.yRot = 0.75F; model.rightLeg.yRot = -0.75F;
                model.leftLeg.zRot = 0.25F; model.rightLeg.zRot = -0.25F;
            }
            case 3 -> {
                model.body.xRot = -0.35F; model.body.zRot = -0.12F;
                model.head.xRot = -0.2F;
                model.leftArm.xRot = -2.55F; model.rightArm.xRot = -2.2F;
                model.leftArm.zRot = 0.9F; model.rightArm.zRot = -0.9F;
                model.leftLeg.xRot = 0.45F; model.rightLeg.xRot = -0.25F;
                model.leftLeg.yRot = 0.32F; model.rightLeg.yRot = -0.32F;
            }
        }
    }
}
