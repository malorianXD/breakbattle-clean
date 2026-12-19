package com.malorianxd.brassdiver.client.mixin;

import com.malorianxd.brassdiver.client.HarpoonGunPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the 0.9 gun grip at Forge's former transformer call site. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    private void brassdiver$poseRightArm(LivingEntity entity, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (HarpoonGunPose.applyPose(model, entity, HumanoidArm.RIGHT)) {
            ci.cancel();
        }
    }

    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    private void brassdiver$poseLeftArm(LivingEntity entity, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (HarpoonGunPose.applyPose(model, entity, HumanoidArm.LEFT)) {
            ci.cancel();
        }
    }
}
