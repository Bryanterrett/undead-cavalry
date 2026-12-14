package com.cd.undeadcavalry;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;

public class RadianceClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (var world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 150 0.5 0 9");
			world.getConnection().waitForChunksDownload();
			server.runCommand("fill -6 149 -5 6 156 8 minecraft:stone hollow");
			server.runCommand("tp @a 0.5 150 0.5 0 9");
			server.runOnServer(mc -> {
				var level = mc.overworld();
				var pattern = level.registryAccess().getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, Radiance.PATTERN));
				int x = -1;
				for (var dust : new net.minecraft.world.item.Item[]{Items.GLOWSTONE_DUST, Items.REDSTONE}) {
					var stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
					stand.snapTo(0.5 + x * 0.75, 150, 4, 180, 0);
					var armor = new net.minecraft.world.item.Item[]{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
					var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
					for (int i = 0; i < slots.length; i++) {
						stand.setItemSlot(slots[i], SmithingTrimRecipe.applyTrim(new ItemStack(armor[i]), new ItemStack(dust), pattern));
					}
					level.addFreshEntity(stand);
					x += 2;
				}
			});
			context.waitTicks(80);
			context.takeScreenshot("radiance_dark");
			server.runCommand("fill -5 155 -4 5 155 7 minecraft:sea_lantern");
			context.waitTicks(30);
			context.takeScreenshot("radiance_light");

			// Showcase Commander's Crown worn (fresh + legacy) vs vanilla Golden Helmet, and held in hand
			server.runCommand("kill @e[type=minecraft:armor_stand]");
			server.runOnServer(mc -> {
				var level = mc.overworld();
				var dummy = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
				Commander.equip(dummy);
				var freshCrown = dummy.getItemBySlot(EquipmentSlot.HEAD).copy();
				freshCrown.remove(DataComponents.ENCHANTMENTS); // Keep clear visual of texture without glint washout
				var legacyCrown = new ItemStack(Items.GOLDEN_HELMET);
				legacyCrown.set(DataComponents.ITEM_MODEL, Commander.CROWN_MODEL);
				var vanillaHelmet = new ItemStack(Items.GOLDEN_HELMET);

				var player = mc.getPlayerList().getPlayers().getFirst();
				player.setItemSlot(EquipmentSlot.MAINHAND, freshCrown.copy());

				ItemStack[] helmets = {vanillaHelmet, freshCrown, legacyCrown};
				double[] xs = {-0.7, 0.5, 1.7};
				float[] yaws = {180f, 165f, 195f};
				for (int i = 0; i < helmets.length; i++) {
					var stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
					stand.snapTo(xs[i], 150, 3.0, yaws[i], 0);
					stand.setItemSlot(EquipmentSlot.HEAD, helmets[i]);
					level.addFreshEntity(stand);
				}
			});
			server.runCommand("tp @a 0.5 150.2 0.8 0 6");
			context.waitTicks(20);
			context.takeScreenshot("commanders_crown_showcase");

			// Spawn the full Undead Cavalry encounter to verify Undead King + spear & bow riders render cleanly
			server.runCommand("kill @e[type=minecraft:armor_stand]");
			server.runCommand("difficulty normal");
			server.runCommand("execute positioned 0.5 150 4.5 run undeadcavalry spawn");
			server.runCommand("tp @a 0.5 151.0 0.0 0 12");
			context.waitTicks(15);
			context.takeScreenshot("undead_cavalry_roster");
		}
	}
}
