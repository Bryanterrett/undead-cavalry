package com.cd.undeadcavalry.mixin;

import com.cd.undeadcavalry.Radiance;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SmithingTrimRecipe.class)
abstract class SmithingTrimRecipeMixin {
	// The first component read resolves PROVIDES_TRIM_MATERIAL. Leave the base stack and other recipes alone.
	@ModifyExpressionValue(method = "applyTrim", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private static Object undeadCavalry$material(Object original, ItemStack base, ItemStack addition,
			Holder<TrimPattern> pattern) {
		if (addition.is(Items.GLOWSTONE_DUST) && Radiance.PATTERN.equals(pattern.value().assetId())) {
			return Radiance.GLOWSTONE;
		}
		return original;
	}
}
