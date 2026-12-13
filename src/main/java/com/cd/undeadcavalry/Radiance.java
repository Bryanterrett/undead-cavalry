package com.cd.undeadcavalry;

import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.equipment.trim.MaterialAssetGroup;
import net.minecraft.world.item.equipment.trim.TrimMaterial;

public final class Radiance {
	public static final Identifier PATTERN = Identifier.fromNamespaceAndPath("undead-cavalry", "radiance");
	// Inline material keeps glowstone local to Radiance. The suffix identifies the gold Radiance sprites.
	public static final Holder<TrimMaterial> GLOWSTONE = Holder.direct(new TrimMaterial(
			MaterialAssetGroup.create("gold"),
			Component.translatable("trim_material.undead-cavalry.glowstone").withStyle(ChatFormatting.YELLOW)));
	private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath("undead-cavalry", "radiance_smithing_template"));
	public static final Item TEMPLATE = new SmithingTemplateItem(
			Component.translatable("item.minecraft.smithing_template.armor_trim.applies_to").withStyle(ChatFormatting.BLUE),
			Component.translatable("item.undead-cavalry.radiance.ingredients").withStyle(ChatFormatting.BLUE),
			Component.translatable("item.minecraft.smithing_template.armor_trim.base_slot_description"),
			Component.translatable("item.undead-cavalry.radiance.additions"),
			List.of("helmet", "chestplate", "leggings", "boots").stream()
					.map(slot -> Identifier.withDefaultNamespace("container/slot/" + slot)).toList(),
			List.of(Identifier.withDefaultNamespace("container/slot/redstone_dust")),
			new Item.Properties().setId(KEY));

	static void register() {
		Registry.register(BuiltInRegistries.ITEM, KEY, TEMPLATE);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
				.register(output -> output.accept(TEMPLATE));
	}

	private Radiance() {}
}
