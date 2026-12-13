package com.cd.undeadcavalry.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.SpearUseGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSkeleton.class)
abstract class AbstractSkeletonMixin extends Monster {
	private AbstractSkeletonMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void undeadCavalry$addSpearGoal(CallbackInfo ci) {
		// Higher priority than meleeGoal (4); only activates when holding a KINETIC_WEAPON (spear).
		this.goalSelector.addGoal(3, new SpearUseGoal<>(this, 1.0, 1.0, 10.0F, 2.0F));
	}
}
