package com.cd.undeadcavalry;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class RadianceLight extends Block {
	private static final int LIGHT_LEVEL = 7;
	private static final int CLEANUP_INTERVAL = 20;
	private static final BooleanProperty CAVE = BooleanProperty.create("cave");
	private static final List<EquipmentSlot> ARMOR = List.of(
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final Map<ServerLevel, Set<LivingEntity>> WEARERS = new HashMap<>();
	private static final Map<ServerLevel, Set<BlockPos>> ACTIVE = new HashMap<>();
	private static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK,
			Identifier.fromNamespaceAndPath("undead-cavalry", "radiance_light"));
	private static final RadianceLight LIGHT = new RadianceLight(BlockBehaviour.Properties.of()
			.setId(KEY).noCollision().noOcclusion().replaceable().noLootTable().lightLevel(state -> LIGHT_LEVEL));

	private RadianceLight(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(CAVE, false));
	}

	static void register() {
		Registry.register(BuiltInRegistries.BLOCK, KEY, LIGHT);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living) updateWearer(level, living);
		});
		ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
			if (ARMOR.contains(slot) && entity.level() instanceof ServerLevel level) updateWearer(level, entity);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			var wearers = WEARERS.get(level);
			if (wearers != null) wearers.remove(entity);
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> {
			WEARERS.remove(level);
			ACTIVE.remove(level);
		});
		ServerTickEvents.END_LEVEL_TICK.register(RadianceLight::updateLights);
	}

	private static void updateWearer(ServerLevel level, LivingEntity entity) {
		for (EquipmentSlot slot : ARMOR) {
			var trim = entity.getItemBySlot(slot).get(DataComponents.TRIM);
			if (trim != null && Radiance.PATTERN.equals(trim.pattern().value().assetId())) {
				WEARERS.computeIfAbsent(level, key -> new HashSet<>()).add(entity);
				return;
			}
		}
		var wearers = WEARERS.get(level);
		if (wearers != null) wearers.remove(entity);
	}

	private static void updateLights(ServerLevel level) {
		var wearers = WEARERS.getOrDefault(level, Set.of());
		var previous = ACTIVE.getOrDefault(level, Set.of());
		if (wearers.isEmpty() && previous.isEmpty()) return;
		Set<BlockPos> current = new HashSet<>();
		for (LivingEntity entity : wearers) {
			if (!entity.isAlive() || entity.isSpectator()) continue;
			if (!lightAt(level, entity.blockPosition().above(), current)) {
				lightAt(level, entity.blockPosition(), current);
			}
		}
		if (current.isEmpty()) ACTIVE.remove(level);
		else ACTIVE.put(level, current);
		for (BlockPos pos : previous) {
			if (!current.contains(pos) && level.hasChunkAt(pos)) {
				BlockState state = level.getBlockState(pos);
				if (state.is(LIGHT)) restoreAir(level, pos, state);
			}
		}
	}

	private static boolean lightAt(ServerLevel level, BlockPos pos, Set<BlockPos> current) {
		if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return false;
		BlockState state = level.getBlockState(pos);
		if (state.is(LIGHT)) {
			current.add(pos);
			return true;
		}
		if (!state.is(Blocks.AIR) && !state.is(Blocks.CAVE_AIR)) return false;
		if (!level.setBlock(pos, LIGHT.defaultBlockState().setValue(CAVE, state.is(Blocks.CAVE_AIR)), UPDATE_CLIENTS)) {
			return false;
		}
		level.scheduleTick(pos, LIGHT, CLEANUP_INTERVAL);
		current.add(pos);
		return true;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CAVE);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (ACTIVE.getOrDefault(level, Set.of()).contains(pos)) level.scheduleTick(pos, this, CLEANUP_INTERVAL);
		else restoreAir(level, pos, state);
	}

	private static void restoreAir(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, (state.getValue(CAVE) ? Blocks.CAVE_AIR : Blocks.AIR).defaultBlockState(), UPDATE_CLIENTS);
	}
}
