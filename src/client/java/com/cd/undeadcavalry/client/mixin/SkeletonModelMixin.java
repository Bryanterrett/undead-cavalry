package com.cd.undeadcavalry.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SkeletonModel.class)
abstract class SkeletonModelMixin {
	@ModifyExpressionValue(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/SkeletonRenderState;)V",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/SkeletonRenderState;isHoldingBow:Z"))
	private boolean undeadCavalry$preserveSpearPose(boolean isHoldingBow, SkeletonRenderState state) {
		return isHoldingBow
				|| state.rightArmPose == HumanoidModel.ArmPose.SPEAR
				|| state.leftArmPose == HumanoidModel.ArmPose.SPEAR;
	}
}
