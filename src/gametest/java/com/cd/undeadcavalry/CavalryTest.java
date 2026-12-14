package com.cd.undeadcavalry;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.phys.Vec3;

public class CavalryTest {
	@GameTest(maxTicks = 100)
	public void radianceLightsNearbyBlocks(GameTestHelper helper) {
		var level = helper.getLevel();
		var pattern = level.registryAccess().getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, Radiance.PATTERN));
		var stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
		stand.snapTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
		stand.setNoGravity(true);
		var chest = SmithingTrimRecipe.applyTrim(new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.REDSTONE), pattern);
		stand.setItemSlot(EquipmentSlot.CHEST, chest);
		level.addFreshEntity(stand);
		var light = stand.blockPosition().above();
		helper.runAfterDelay(20, () -> {
			int brightness = level.getBrightness(LightLayer.BLOCK, light);
			helper.assertTrue(brightness == 7, "Expected level-7 wearer's light, got " + brightness
					+ " at " + level.getBlockState(light) + "; wearer at " + stand.blockPosition());
			helper.assertTrue(level.getBrightness(LightLayer.BLOCK, light.east()) == 6, "Expected light to reach adjacent blocks");
			stand.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			helper.succeedWhen(() -> helper.assertTrue(level.getBrightness(LightLayer.BLOCK, light) == 0,
					"Light should clear after unequipping"));
		});
	}

	@GameTest
	public void smithRadiance(GameTestHelper helper) {
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		var registry = helper.getLevel().registryAccess();
		var ops = registry.createSerializationContext(NbtOps.INSTANCE);
		int count = 0;
		for (var armor : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.TRIMMABLE_ARMOR)) {
			var base = new ItemStack(armor);
			base.setDamageValue(7);
			base.set(DataComponents.CUSTOM_NAME, Component.literal("Test armor"));
			base.enchant(registry.getOrThrow(Enchantments.PROTECTION), 2);
			var input = base.copy();
			for (var material : new net.minecraft.world.item.Item[]{Items.GLOWSTONE_DUST, Items.REDSTONE}) {
				var menu = new SmithingMenu(1, player.getInventory());
				menu.getSlot(0).set(new ItemStack(Radiance.TEMPLATE, 2));
				menu.getSlot(1).set(input);
				menu.getSlot(2).set(new ItemStack(material, 2));
				var result = menu.getSlot(3).remove(1);
				helper.assertTrue(!result.isEmpty(), "No smithing result for " + armor + " and " + material);
				menu.getSlot(3).onTake(player, result);
				helper.assertTrue(menu.getSlot(0).getItem().getCount() == 1 && menu.getSlot(2).getItem().getCount() == 1
						&& !menu.getSlot(1).hasItem(), "Incorrect input consumption");
				var encoded = ItemStack.CODEC.encodeStart(ops, result).getOrThrow();
				input = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
				var trim = input.get(DataComponents.TRIM);
				helper.assertTrue(trim != null && Radiance.PATTERN.equals(trim.pattern().value().assetId())
						&& trim.material().value().paletteId().equals(
								material == Items.REDSTONE ? TrimMaterials.Palette.REDSTONE.id() : TrimMaterials.Palette.GOLD.id()),
						"Wrong trim after save/load");
				var check = input.copy();
				check.remove(DataComponents.TRIM);
				helper.assertTrue(ItemStack.isSameItemSameComponents(base, check), "Armor data changed");
			}
			count++;
		}
		helper.assertTrue(count >= 29, "Missing trimmable armor");
		helper.succeed();
	}

	@GameTest
	public void spawnEncounter(GameTestHelper helper) {
		var level = helper.getLevel();
		var server = level.getServer();
		var source = server.createCommandSourceStack().withLevel(level)
				.withPosition(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
		server.getCommands().performPrefixedCommand(source, "undeadcavalry spawn");

		var riders = helper.findEntities(EntityTypes.SKELETON, 2, 1, 2, 5);
		helper.assertTrue(riders.size() == 6, "Expected six riders, got " + riders.size());
		for (var rider : riders) {
			helper.assertTrue(rider.getVehicle() instanceof SkeletonHorse horse && !horse.isTrap(),
					"Expected a mounted rider on a disarmed horse");
			int expected = Commander.isCommander(rider) ? 40 : 30;
			helper.assertTrue(rider.getHealth() == expected && rider.getMaxHealth() == expected, "Wrong rider health");
		}
		var escorts = riders.stream().filter(rider -> !Commander.isCommander(rider)).toList();
		helper.assertTrue(escorts.size() == 5, "Expected five escorts, got " + escorts.size());
		long bowEscorts = escorts.stream().filter(rider -> rider.getMainHandItem().is(Items.BOW)).count();
		long spearEscorts = escorts.stream().filter(rider -> rider.getMainHandItem().is(Items.IRON_SPEAR)).count();
		helper.assertTrue(bowEscorts == 3, "Expected three bow escorts, got " + bowEscorts);
		helper.assertTrue(spearEscorts == 2, "Expected two spear escorts, got " + spearEscorts);

		var escort = escorts.getFirst();
		escort.getVehicle().kill(level);
		helper.assertTrue(escort.getVehicle() == null, "Killing a horse should immediately dismount its rider");
		helper.assertTrue(escort.isAlive(), "The rider should survive its horse");
		var named = riders.stream().filter(rider -> rider.hasCustomName()).toList();
		helper.assertTrue(named.size() == 1, "Expected one king");
		var king = named.getFirst();
		helper.assertTrue(king.isCustomNameVisible() && king.getName().getString().equals("Undead King"),
				"Expected visible Undead King name");
		var helmet = king.getItemBySlot(EquipmentSlot.HEAD);
		helper.assertTrue(helmet.is(Items.GOLDEN_HELMET) && helmet.is(ItemTags.PIGLIN_SAFE_ARMOR), "Missing golden helmet");
		helper.assertTrue(Commander.CROWN_MODEL.equals(helmet.get(DataComponents.ITEM_MODEL)),
				"Expected the crown item model on the golden helmet");
		var equippable = helmet.get(DataComponents.EQUIPPABLE);
		helper.assertTrue(equippable != null && equippable.assetId().equals(java.util.Optional.of(Commander.CROWN_EQUIPMENT_ASSET)),
				"Expected the crown equipment asset on the golden helmet");
		helper.assertTrue(helmet.get(DataComponents.ENCHANTMENTS)
				.getLevel(level.registryAccess().getOrThrow(Enchantments.PROTECTION)) == 5, "Expected Protection V");

		// Undead King must be immune while any escort skeleton is alive (Creaking-style protection)
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		king.setInvulnerableTime(0);
		helper.assertTrue(CavalryEncounter.isProtected(king), "Expected king to be protected while escorts live");
		boolean damagedWhileProtected = king.hurtServer(level, level.damageSources().playerAttack(player), 1000);
		helper.assertTrue(!damagedWhileProtected && king.isAlive() && king.getHealth() == 40,
				"Undead King should take no damage while escorts are alive");

		// Kill 4 of 5 escorts: king must still be immune
		for (int i = 0; i < 4; i++) {
			var e = escorts.get(i);
			e.setInvulnerableTime(0);
			e.hurtServer(level, level.damageSources().playerAttack(player), 1000);
			helper.assertTrue(!e.isAlive(), "Escort should die");
		}
		helper.assertTrue(CavalryEncounter.isProtected(king), "Expected king to stay protected while last escort lives");
		king.setInvulnerableTime(0);
		helper.assertTrue(!king.hurtServer(level, level.damageSources().playerAttack(player), 1000) && king.isAlive(),
				"Undead King should still be immune with one escort remaining");

		// Kill the final escort: king becomes vulnerable and can now be killed
		var lastEscort = escorts.get(4);
		lastEscort.setInvulnerableTime(0);
		lastEscort.hurtServer(level, level.damageSources().playerAttack(player), 1000);
		helper.assertTrue(!lastEscort.isAlive(), "Final escort should die");
		helper.assertTrue(!CavalryEncounter.isProtected(king), "Expected king to become vulnerable after all escorts die");

		king.setInvulnerableTime(0);
		king.hurtServer(level, level.damageSources().playerAttack(player), 1000);
		helper.assertTrue(!king.isAlive(), "Undead King should die once all escorts are defeated");
		var drops = helper.findEntities(EntityTypes.ITEM, 2, 1, 2, 5);
		helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Radiance.TEMPLATE)), "Missing template");
		helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.BOW)
				&& drop.getItem().getHoverName().getString().equals("Netherite Bow")), "Missing bow");
		helper.assertTrue(helper.findEntities(EntityTypes.ITEM, 2, 1, 2, 5).stream()
				.anyMatch(drop -> drop.getItem().is(Items.GOLDEN_HELMET)), "Missing helmet drop");
		helper.succeed();
	}
}
