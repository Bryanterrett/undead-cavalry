package com.cd.undeadcavalry.mixin;

import com.cd.undeadcavalry.Commander;
import com.cd.undeadcavalry.Radiance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class CommanderLootMixin {
	@Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
	private void undeadCavalry$dropTemplate(ServerLevel level, DamageSource source, boolean playerKill, CallbackInfo ci) {
		Mob mob = (Mob) (Object) this;
		// Guaranteed for player-credited kills, independently of the two equipment drops.
		if (playerKill && Commander.isCommander(mob)) {
			mob.spawnAtLocation(level, Radiance.TEMPLATE);
		}
	}
}
