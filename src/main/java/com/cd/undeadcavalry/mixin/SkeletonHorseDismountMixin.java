package com.cd.undeadcavalry.mixin;

import com.cd.undeadcavalry.CavalryEncounter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class SkeletonHorseDismountMixin {
	@Inject(method = "die", at = @At("HEAD"))
	private void undeadCavalry$dismountRiders(DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof SkeletonHorse horse) {
			for (var passenger : horse.getPassengers()) {
				if (CavalryEncounter.isRider(passenger)) passenger.stopRiding();
			}
		}
	}
}
