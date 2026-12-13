package com.cd.undeadcavalry.mixin;

import com.cd.undeadcavalry.CavalryEncounter;
import com.cd.undeadcavalry.Commander;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.equine.SkeletonTrapGoal;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SkeletonTrapGoal.class)
abstract class SkeletonTrapGoalMixin {
	@Shadow @Final private SkeletonHorse horse;
	@Shadow private void enchant(Skeleton skeleton, EquipmentSlot slot, DifficultyInstance difficulty) {}
	@Unique private int undeadCavalry$escortsSpawned;

	@Inject(method = "tick", at = @At("HEAD"))
	private void undeadCavalry$resetEscortCounter(CallbackInfo ci) {
		this.undeadCavalry$escortsSpawned = 0;
	}

	@ModifyConstant(method = "tick", constant = @Constant(intValue = 3), allow = 1)
	private int undeadCavalry$additionalRiders(int original) {
		// Vanilla mounts the Undead King before this loop; 5 escorts = 3 bow + 2 spear riders.
		return CavalryEncounter.ESCORT_COUNT;
	}

	@Inject(method = "createSkeleton", at = @At("RETURN"))
	private void undeadCavalry$configureRider(DifficultyInstance difficulty, AbstractHorse mount,
			CallbackInfoReturnable<Skeleton> callback) {
		Skeleton rider = callback.getReturnValue();
		if (rider == null) {
			return;
		}

		rider.addTag(CavalryEncounter.RIDER_TAG_PREFIX + this.horse.getUUID());
		rider.getAttribute(Attributes.MAX_HEALTH).setBaseValue(mount == this.horse
				? CavalryEncounter.COMMANDER_HEALTH : CavalryEncounter.RIDER_HEALTH);
		rider.setHealth(rider.getMaxHealth());

		if (mount == this.horse) {
			Commander.equip(rider);
		} else {
			int escortIndex = this.undeadCavalry$escortsSpawned++;
			if (escortIndex >= CavalryEncounter.BOW_ESCORT_COUNT) {
				rider.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
				this.enchant(rider, EquipmentSlot.MAINHAND, difficulty);
				rider.reassessWeaponGoal();
			}
		}
	}
}
