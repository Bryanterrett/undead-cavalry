package com.cd.undeadcavalry.mixin;

import com.cd.undeadcavalry.CavalryEncounter;
import com.cd.undeadcavalry.Commander;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class CommanderProtectionMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void undeadCavalry$protectKing(ServerLevel level, DamageSource source, float amount,
			CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Skeleton king
				&& Commander.isCommander(king)
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& CavalryEncounter.isProtected(king)) {
			CavalryEncounter.onProtectedHit(level, king, source);
			cir.setReturnValue(false);
		}
	}
}
