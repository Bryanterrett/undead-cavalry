package com.cd.undeadcavalry;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class Commander {
	private static final String TAG = "undead-cavalry.commander";
	public static final Identifier CROWN_MODEL = Identifier.fromNamespaceAndPath("undead-cavalry", "commanders_crown");
	public static final ResourceKey<EquipmentAsset> CROWN_EQUIPMENT_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, CROWN_MODEL);

	public static boolean isCommander(Entity entity) {
		return entity instanceof Skeleton && entity.entityTags().contains(TAG);
	}

	public static void equip(Skeleton rider) {
		rider.addTag(TAG);
		rider.setCustomName(Component.literal("Undead King"));
		rider.setCustomNameVisible(true);
		rider.setCanPickUpLoot(false);

		ItemStack crown = new ItemStack(Items.GOLDEN_HELMET);
		crown.set(DataComponents.CUSTOM_NAME, Component.literal("Commander's Crown"));
		crown.set(DataComponents.ITEM_MODEL, CROWN_MODEL);
		Equippable equippable = crown.get(DataComponents.EQUIPPABLE);
		if (equippable != null) {
			crown.set(DataComponents.EQUIPPABLE, new Equippable(
					equippable.slot(),
					equippable.equipSound(),
					Optional.of(CROWN_EQUIPMENT_ASSET),
					equippable.cameraOverlay(),
					equippable.allowedEntities(),
					equippable.dispensable(),
					equippable.swappable(),
					equippable.damageOnHurt(),
					equippable.equipOnInteract(),
					equippable.canBeSheared(),
					equippable.shearingSound()));
		}
		crown.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
		crown.enchant(rider.registryAccess().getOrThrow(Enchantments.PROTECTION), 5);
		rider.setItemSlot(EquipmentSlot.HEAD, crown);
		rider.setGuaranteedDrop(EquipmentSlot.HEAD);

		// AbstractSkeleton checks for Items.BOW by identity. Preserve the trap's bow and enchantments.
		ItemStack bow = rider.getMainHandItem();
		bow.set(DataComponents.ITEM_NAME, Component.literal("Netherite Bow"));
		bow.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("undead-cavalry", "netherite_bow"));
		rider.setGuaranteedDrop(EquipmentSlot.MAINHAND);
	}

	private Commander() {}
}
