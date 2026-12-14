package com.cd.undeadcavalry.client.mixin;

import com.cd.undeadcavalry.Commander;
import com.cd.undeadcavalry.Radiance;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerRendererMixin {
	// Ensures crowns collected before EQUIPPABLE was overridden also use the worn crown texture.
	@ModifyVariable(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;"
			+ "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
			+ "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
			argsOnly = true, ordinal = 0, require = 1, allow = 1,
			at = @At("HEAD"))
	private ResourceKey<EquipmentAsset> undeadCavalry$crownAsset(ResourceKey<EquipmentAsset> asset,
			EquipmentClientInfo.LayerType layer, ResourceKey<EquipmentAsset> originalAsset,
			Model<?> model, Object state, ItemStack stack) {
		if (EquipmentAssets.GOLD.equals(asset) && Commander.CROWN_MODEL.equals(stack.get(DataComponents.ITEM_MODEL))) {
			return Commander.CROWN_EQUIPMENT_ASSET;
		}
		return asset;
	}

	// Only the trim submission follows RenderTypes.armorTrim. Keep the base, dye and foil lighting untouched.
	@ModifyVariable(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;"
			+ "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
			+ "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
			argsOnly = true, ordinal = 0, require = 1, allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorTrim(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private int undeadCavalry$trimLight(int light, EquipmentClientInfo.LayerType layer, ResourceKey<EquipmentAsset> asset,
			Model<?> model, Object state, ItemStack stack) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		return trim != null && Radiance.PATTERN.equals(trim.pattern().value().assetId()) ? LightCoordsUtil.FULL_BRIGHT : light;
	}
}
