package com.cd.undeadcavalry;

import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.equine.SkeletonTrapGoal;

public class UndeadCavalry implements ModInitializer {
	@Override
	public void onInitialize() {
		Radiance.register();
		CavalryEncounter.register();
		RadianceLight.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
			dispatcher.register(Commands.literal("undeadcavalry")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("spawn").executes(context -> spawn(context.getSource())))));
	}

	private static int spawn(CommandSourceStack source) {
		ServerLevel level = source.getLevel();
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			source.sendFailure(Component.literal("Choose Easy, Normal or Hard to spawn the Undead Cavalry."));
			return 0;
		}

		SkeletonHorse horse = EntityTypes.SKELETON_HORSE.create(level, EntitySpawnReason.EVENT);
		if (horse == null) {
			source.sendFailure(Component.literal("Could not create the trap horse."));
			return 0;
		}
		horse.snapTo(source.getPosition());
		horse.setTrap(true);
		horse.setAge(0);
		if (!level.addFreshEntity(horse)) {
			source.sendFailure(Component.literal("Could not spawn the trap horse."));
			return 0;
		}

		// Skip the proximity check. The vanilla goal disarms the trap as it fires.
		new SkeletonTrapGoal(horse).tick();
		source.sendSuccess(() -> Component.literal("Spawned the Undead Cavalry."), true);
		return 1;
	}
}
