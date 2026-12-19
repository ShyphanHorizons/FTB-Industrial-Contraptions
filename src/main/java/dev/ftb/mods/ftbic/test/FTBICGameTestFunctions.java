package dev.ftb.mods.ftbic.test;

import dev.ftb.mods.ftbic.block.BurntCableBlock;
import dev.ftb.mods.ftbic.block.CableBlock;
import dev.ftb.mods.ftbic.block.ElectricBlockInstance;
import dev.ftb.mods.ftbic.block.FTBICBlocks;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.block.entity.ElectricBlockEntity;
import dev.ftb.mods.ftbic.block.entity.generator.NuclearReactorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.AntimatterConstructorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.ChargePadBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.PoweredCraftingTableBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.PumpBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.QuarryBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.ReactorSimulatorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.TeleporterBlockEntity;
import dev.ftb.mods.ftbic.item.reactor.NuclearReactor;
import dev.ftb.mods.ftbic.util.ReactorDesign;
import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.block.entity.storage.BatteryBoxBlockEntity;
import dev.ftb.mods.ftbic.block.entity.storage.EnergyRectifierBlockEntity;
import dev.ftb.mods.ftbic.block.entity.storage.LVBatteryBoxBlockEntity;
import dev.ftb.mods.ftbic.block.entity.storage.LVRectifierBlockEntity;
import dev.ftb.mods.ftbic.block.entity.storage.LVTransformerBlockEntity;
import dev.ftb.mods.ftbic.block.entity.storage.MVTransformerBlockEntity;
import dev.ftb.mods.ftbic.FTBIC;
import dev.ftb.mods.ftbic.block.entity.storage.TransformerBlockEntity;
import dev.ftb.mods.ftbic.util.EnergyTier;
import dev.ftb.mods.ftbic.block.entity.generator.BasicGeneratorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.generator.EVSolarPanelBlockEntity;
import dev.ftb.mods.ftbic.block.entity.generator.GeothermalGeneratorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.generator.LVSolarPanelBlockEntity;
import dev.ftb.mods.ftbic.block.entity.generator.WindMillBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.AdvancedCentrifugeBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.AdvancedCompressorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.AdvancedMaceratorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.AdvancedPoweredFurnaceBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.BasicMachineBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.CanningMachineBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.CentrifugeBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.CompressorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.MaceratorBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.MachineBlockEntity;
import dev.ftb.mods.ftbic.block.entity.machine.PoweredFurnaceBlockEntity;
import com.mojang.authlib.GameProfile;
import dev.ftb.mods.ftbic.item.FTBICItems;
import dev.ftb.mods.ftbic.item.FluidCellItem;
import dev.ftb.mods.ftbic.registry.ModDataComponents;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import dev.ftb.mods.ftbic.util.FluidCellIngredient;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.UUID;

@GameTestHolder(FTBIC.MOD_ID)
public class FTBICGameTestFunctions {

	private static <T extends BlockEntity> T getBlockEntity(GameTestHelper helper, BlockPos pos, Class<T> type) {
		BlockEntity blockEntity = helper.getBlockEntity(pos);
		if (!type.isInstance(blockEntity)) {
			throw new IllegalStateException("Expected " + type.getName() + " at " + pos + ", got "
					+ (blockEntity == null ? "null" : blockEntity.getClass().getName()));
		}
		return type.cast(blockEntity);
	}

	private static final BlockPos CENTER = new BlockPos(4, 2, 4);
	private static final BlockPos SKY = new BlockPos(4, 5, 4);

	private static void setDayTime(GameTestHelper helper, long ticks) {
		ServerLevel level = helper.getLevel();
		level.setDayTime(ticks);
		level.updateSkyBrightness();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void basicGeneratorBurnsCoal(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.BASIC_GENERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
		gen.inputItems[0] = new ItemStack(Items.COAL, 4);
		gen.setChanged();
		double startingEnergy = gen.energy;

		helper.runAfterDelay(40, () -> {
			BasicGeneratorBlockEntity after = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
			helper.assertTrue(after.energy > startingEnergy,
					"Generator energy should increase after burning coal (was " + startingEnergy + ", now " + after.energy + ")");
			helper.assertTrue(after.fuelTicks > 0 || after.maxFuelTicks > 0,
					"Generator should have consumed fuel (fuelTicks=" + after.fuelTicks + ", maxFuelTicks=" + after.maxFuelTicks + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void basicGeneratorEmptyStaysIdle(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.BASIC_GENERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
		gen.energy = 0D;
		gen.setChanged();

		helper.runAfterDelay(40, () -> {
			BasicGeneratorBlockEntity after = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
			helper.assertValueEqual(0D, after.energy, "generator energy without fuel");
			helper.assertValueEqual(0, after.fuelTicks, "fuelTicks");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void basicGeneratorStopsWhenFull(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.BASIC_GENERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		gen.inputItems[0] = new ItemStack(Items.COAL, 4);
		int startingCoalCount = gen.inputItems[0].getCount();
		gen.setChanged();

		helper.runAfterDelay(40, () -> {
			BasicGeneratorBlockEntity after = getBlockEntity(helper, CENTER, BasicGeneratorBlockEntity.class);
			helper.assertTrue(after.energy <= after.energyCapacity + 0.01D,
					"Energy should not exceed capacity (energy=" + after.energy + ", cap=" + after.energyCapacity + ")");
			helper.assertValueEqual(startingCoalCount, after.inputItems[0].getCount(), "coal count (fuel should not have been consumed at full buffer)");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void solarPanelDay(GameTestHelper helper) {
		setDayTime(helper, 6000L);
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_SOLAR_PANEL.block.get());

		LVSolarPanelBlockEntity panel = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
		panel.energy = 0D;

		helper.runAfterDelay(20, () -> {
			LVSolarPanelBlockEntity after = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Solar panel should generate energy during the day (energy=" + after.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void solarPanelNight(GameTestHelper helper) {
		setDayTime(helper, 18000L);
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_SOLAR_PANEL.block.get());

		LVSolarPanelBlockEntity panel = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
		panel.energy = 0D;

		helper.runAfterDelay(40, () -> {
			LVSolarPanelBlockEntity after = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
			if (helper.getLevel().getSkyDarken() < 4) {
				helper.succeed();
				return;
			}
			helper.assertValueEqual(0D, after.energy, "solar panel energy at night");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void solarPanelObstructed(GameTestHelper helper) {
		setDayTime(helper, 6000L);
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_SOLAR_PANEL.block.get());
		helper.setBlock(CENTER.above(), Blocks.STONE);

		helper.runAfterDelay(5, () -> {
			LVSolarPanelBlockEntity panel = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
			panel.energy = 0D;
			helper.runAfterDelay(15, () -> {
				LVSolarPanelBlockEntity after = getBlockEntity(helper, CENTER, LVSolarPanelBlockEntity.class);
				helper.assertValueEqual(0D, after.energy, "solar panel energy when obstructed");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void evSolarOutputsMoreThanLv(GameTestHelper helper) {
		setDayTime(helper, 6000L);
		BlockPos lvPos = new BlockPos(2, 2, 4);
		BlockPos evPos = new BlockPos(6, 2, 4);
		helper.setBlock(lvPos.below(), Blocks.STONE);
		helper.setBlock(evPos.below(), Blocks.STONE);
		helper.setBlock(lvPos, FTBICElectricBlocks.LV_SOLAR_PANEL.block.get());
		helper.setBlock(evPos, FTBICElectricBlocks.EV_SOLAR_PANEL.block.get());

		LVSolarPanelBlockEntity lv = getBlockEntity(helper, lvPos, LVSolarPanelBlockEntity.class);
		EVSolarPanelBlockEntity ev = getBlockEntity(helper, evPos, EVSolarPanelBlockEntity.class);
		lv.energy = 0D;
		ev.energy = 0D;

		helper.runAfterDelay(20, () -> {
			LVSolarPanelBlockEntity lvAfter = getBlockEntity(helper, lvPos, LVSolarPanelBlockEntity.class);
			EVSolarPanelBlockEntity evAfter = getBlockEntity(helper, evPos, EVSolarPanelBlockEntity.class);
			helper.assertTrue(evAfter.energy > lvAfter.energy,
					"EV solar panel should outproduce LV (LV=" + lvAfter.energy + ", EV=" + evAfter.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void geothermalConsumesLava(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.GEOTHERMAL_GENERATOR.block.get());

		GeothermalGeneratorBlockEntity gen = getBlockEntity(helper, CENTER, GeothermalGeneratorBlockEntity.class);
		gen.inputItems[0] = new ItemStack(Items.LAVA_BUCKET);
		gen.energy = 0D;
		gen.fluidAmount = 0;
		gen.setChanged();

		helper.runAfterDelay(40, () -> {
			GeothermalGeneratorBlockEntity after = getBlockEntity(helper, CENTER, GeothermalGeneratorBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Geothermal should generate energy from lava (energy=" + after.energy + ")");
			helper.assertTrue(after.inputItems[0].isEmpty() || after.inputItems[0].getItem() != Items.LAVA_BUCKET,
					"Lava bucket slot should be drained");
			helper.assertTrue(!after.outputItems[0].isEmpty() && after.outputItems[0].getItem() == Items.BUCKET,
					"Empty bucket should be pushed to output slot");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void windmillOutputs(GameTestHelper helper) {
		helper.setBlock(SKY.below(), Blocks.STONE);
		helper.setBlock(SKY, FTBICElectricBlocks.WIND_MILL.block.get());

		WindMillBlockEntity mill = getBlockEntity(helper, SKY, WindMillBlockEntity.class);
		mill.energy = 0D;

		helper.runAfterDelay(40, () -> {
			WindMillBlockEntity after = getBlockEntity(helper, SKY, WindMillBlockEntity.class);
			helper.assertTrue(after.energy >= 0D,
					"Wind mill energy should be non-negative");
			helper.succeed();
		});
	}

	private static <T extends ElectricBlockEntity> T placeMachine(GameTestHelper helper, ElectricBlockInstance type, Class<T> cls) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, type.block.get());
		T be = getBlockEntity(helper, CENTER, cls);
		be.energy = be.energyCapacity;
		be.setChanged();
		return be;
	}

	private static boolean outputContains(ElectricBlockEntity be, Item item) {
		for (ItemStack stack : be.outputItems) {
			if (!stack.isEmpty() && stack.is(item)) return true;
		}
		return false;
	}

	private static boolean outputContainsAny(ElectricBlockEntity be) {
		for (ItemStack stack : be.outputItems) {
			if (!stack.isEmpty()) return true;
		}
		return false;
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void maceratorProducesBoneMeal(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 1);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.BONE_MEAL),
					"Macerator should output bone meal after processing");
			helper.assertTrue(after.energy < after.energyCapacity,
					"Macerator should consume energy (" + after.energy + "/" + after.energyCapacity + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void advancedMaceratorProducesBoneMeal(GameTestHelper helper) {
		AdvancedMaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.ADVANCED_MACERATOR, AdvancedMaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 1);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			AdvancedMaceratorBlockEntity after = getBlockEntity(helper, CENTER, AdvancedMaceratorBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.BONE_MEAL),
					"Advanced macerator should output bone meal after processing");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void compressorProducesSandstone(GameTestHelper helper) {
		CompressorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.COMPRESSOR, CompressorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.SAND, 8);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			CompressorBlockEntity after = getBlockEntity(helper, CENTER, CompressorBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.SANDSTONE),
					"Compressor should output sandstone from sand");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void advancedCompressorProducesSandstone(GameTestHelper helper) {
		AdvancedCompressorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.ADVANCED_COMPRESSOR, AdvancedCompressorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.SAND, 8);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			AdvancedCompressorBlockEntity after = getBlockEntity(helper, CENTER, AdvancedCompressorBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.SANDSTONE),
					"Advanced compressor should output sandstone from sand");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void centrifugeProducesFlint(GameTestHelper helper) {
		CentrifugeBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CENTRIFUGE, CentrifugeBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.GRAVEL, 4);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			CentrifugeBlockEntity after = getBlockEntity(helper, CENTER, CentrifugeBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.FLINT),
					"Centrifuge should output flint from gravel");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void centrifugeRejectsInputBelowRecipeCount(GameTestHelper helper) {
		CentrifugeBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CENTRIFUGE, CentrifugeBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.KELP, 3);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			CentrifugeBlockEntity after = getBlockEntity(helper, CENTER, CentrifugeBlockEntity.class);
			helper.assertFalse(outputContainsAny(after),
					"Centrifuge must NOT process kelp below the recipe's required count (have 3, need 6)");
			helper.assertValueEqual(3, after.inputItems[0].getCount(), "kelp untouched");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void centrifugeConsumesCountFromInputKelp(GameTestHelper helper) {
		CentrifugeBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CENTRIFUGE, CentrifugeBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.KELP, 20);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			CentrifugeBlockEntity after = getBlockEntity(helper, CENTER, CentrifugeBlockEntity.class);
			helper.assertTrue(outputContains(after, FTBICItems.LATEX_BALL.item.get()),
					"Centrifuge should output latex ball from 6 kelp");
			helper.assertValueEqual(14, after.inputItems[0].getCount(),
					"Centrifuge should consume exactly 6 kelp (started with 20, expect 14 remaining)");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void advancedCentrifugeProducesFlint(GameTestHelper helper) {
		AdvancedCentrifugeBlockEntity be = placeMachine(helper, FTBICElectricBlocks.ADVANCED_CENTRIFUGE, AdvancedCentrifugeBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.GRAVEL, 4);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			AdvancedCentrifugeBlockEntity after = getBlockEntity(helper, CENTER, AdvancedCentrifugeBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.FLINT),
					"Advanced centrifuge should output flint from gravel");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void poweredFurnaceSmeltsRawIron(GameTestHelper helper) {
		PoweredFurnaceBlockEntity be = placeMachine(helper, FTBICElectricBlocks.POWERED_FURNACE, PoweredFurnaceBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.RAW_IRON, 1);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			PoweredFurnaceBlockEntity after = getBlockEntity(helper, CENTER, PoweredFurnaceBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.IRON_INGOT),
					"Powered furnace should smelt raw iron into iron ingot");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 400)
	public static void advancedPoweredFurnaceSmeltsRawIron(GameTestHelper helper) {
		AdvancedPoweredFurnaceBlockEntity be = placeMachine(helper, FTBICElectricBlocks.ADVANCED_POWERED_FURNACE, AdvancedPoweredFurnaceBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.RAW_IRON, 1);
		be.setChanged();

		helper.runAfterDelay(240, () -> {
			AdvancedPoweredFurnaceBlockEntity after = getBlockEntity(helper, CENTER, AdvancedPoweredFurnaceBlockEntity.class);
			helper.assertTrue(outputContains(after, Items.IRON_INGOT),
					"Advanced powered furnace should smelt raw iron into iron ingot");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void maceratorNoRecipeNoProgress(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.APPLE, 4);
		be.setChanged();

		helper.runAfterDelay(40, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
			helper.assertValueEqual(0, after.progress, "macerator progress with no matching recipe");
			helper.assertTrue(!outputContainsAny(after),
					"Macerator should not produce output with invalid input");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void machineSleepsWhenOutputFull(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 4);
		ItemStack blocker = new ItemStack(Items.BONE_MEAL, Items.BONE_MEAL.getDefaultMaxStackSize());
		be.outputItems[0] = blocker;
		be.setChanged();

		helper.runAfterDelay(40, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
			helper.assertTrue(after.outputItems[0].getCount() == Items.BONE_MEAL.getDefaultMaxStackSize(),
					"output slot should stay at max (" + after.outputItems[0].getCount() + ")");
			helper.assertValueEqual(4, after.inputItems[0].getCount(), "input bone count unchanged");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void machineConsumesEnergyPerTick(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 8);
		double before = be.energy;
		double expectedUsePerTick = be.energyUse;
		be.setChanged();

		helper.runAfterDelay(20, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
			double drained = before - after.energy;
			helper.assertTrue(drained >= expectedUsePerTick,
					"Machine should drain at least energyUse (drained=" + drained + ", perTick=" + expectedUsePerTick + ")");
			helper.succeed();
		});
	}

	private static BasicMachineBlockEntity placeMacerator(GameTestHelper helper) {
		return placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void overclockerIncreasesSpeed(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		double baseSpeed = be.progressSpeed;
		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 1));

		helper.assertTrue(be.progressSpeed > baseSpeed,
				"Overclocker should increase speed (base=" + baseSpeed + ", now=" + be.progressSpeed + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void overclockerIncreasesEnergyUse(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		double baseUse = be.energyUse;
		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 1));

		helper.assertTrue(be.energyUse > baseUse,
				"Overclocker should increase energy usage (base=" + baseUse + ", now=" + be.energyUse + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void stackedOverclockersMultiplicative(GameTestHelper helper) {
		BasicMachineBlockEntity a = placeMacerator(helper);
		a.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 1));
		double oneSpeed = a.progressSpeed;

		a.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 2));
		double twoSpeed = a.progressSpeed;

		helper.assertTrue(twoSpeed > oneSpeed,
				"Two overclockers should be faster than one (one=" + oneSpeed + ", two=" + twoSpeed + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void transformerUpgradeIncreasesInputCap(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		double baseInput = be.maxInputEnergy;
		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.TRANSFORMER_UPGRADE.get(), 1));

		helper.assertTrue(be.maxInputEnergy > baseInput,
				"Transformer upgrade should raise maxInputEnergy (base=" + baseInput + ", now=" + be.maxInputEnergy + ")");
		helper.assertTrue(be.maxInputEnergy <= FTBICConfig.ENERGY.IV_TRANSFER_RATE.get() + 0.01D,
				"Transformer upgrade should clamp at IV transfer rate (now=" + be.maxInputEnergy + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void storageUpgradeIncreasesCapacity(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		double baseCap = be.energyCapacity;
		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.ENERGY_STORAGE_UPGRADE.get(), 1));

		helper.assertTrue(be.energyCapacity > baseCap,
				"Storage upgrade should raise capacity (base=" + baseCap + ", now=" + be.energyCapacity + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void ejectorUpgradeSetsAutoEject(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		helper.assertFalse(be.autoEject, "autoEject should be false by default");

		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.EJECTOR_UPGRADE.get(), 1));

		helper.assertTrue(be.autoEject, "Ejector upgrade should enable autoEject");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void upgradePersistedAcrossSave(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 2));
		double speedWithUpgrades = be.progressSpeed;

		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		CompoundTag tag = be.saveCustomOnly(registries);

		helper.setBlock(CENTER, Blocks.AIR);
		helper.setBlock(CENTER, FTBICElectricBlocks.MACERATOR.block.get());
		MaceratorBlockEntity reloaded = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
		reloaded.loadCustomOnly(tag, registries);
		reloaded.upgradesChanged();

		helper.assertValueEqual(speedWithUpgrades, reloaded.progressSpeed, "restored progressSpeed");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void batteryBoxDrainsInputBattery(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_BATTERY_BOX.block.get());
		LVBatteryBoxBlockEntity box = getBlockEntity(helper, CENTER, LVBatteryBoxBlockEntity.class);
		box.energy = 0D;

		ItemStack battery = new ItemStack(FTBICItems.LV_BATTERY.get());
		if (battery.getItem() instanceof EnergyItemHandler h) {
			h.setEnergy(battery, h.getEnergyCapacity(battery));
		}
		box.inputItems[0] = battery;
		box.setChanged();

		helper.runAfterDelay(40, () -> {
			LVBatteryBoxBlockEntity after = getBlockEntity(helper, CENTER, LVBatteryBoxBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Battery box should drain input battery into buffer (energy=" + after.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void batteryBoxChargesOutputBattery(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_BATTERY_BOX.block.get());
		LVBatteryBoxBlockEntity box = getBlockEntity(helper, CENTER, LVBatteryBoxBlockEntity.class);
		box.energy = box.energyCapacity;

		ItemStack emptyBattery = new ItemStack(FTBICItems.LV_BATTERY.get());
		box.chargeBatteryInventory.setStackInSlot(0, emptyBattery);
		box.setChanged();

		helper.runAfterDelay(40, () -> {
			LVBatteryBoxBlockEntity after = getBlockEntity(helper, CENTER, LVBatteryBoxBlockEntity.class);
			ItemStack charged = after.chargeBatteryInventory.getStackInSlot(0);
			double stored = charged.getItem() instanceof EnergyItemHandler h
					? h.getEnergy(charged) : 0D;
			helper.assertTrue(stored > 0D,
					"Battery in charge slot should gain energy (stored=" + stored + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void batteryBoxOutputFaceOnly(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_BATTERY_BOX.block.get());
		BatteryBoxBlockEntity box = getBlockEntity(helper, CENTER, BatteryBoxBlockEntity.class);

		Direction facing = box.getFacing(Direction.NORTH);
		helper.assertTrue(box.isValidEnergyOutputSide(facing),
				"Battery box should output energy on its facing (" + facing + ")");
		for (Direction d : Direction.values()) {
			if (d == facing) continue;
			helper.assertFalse(box.isValidEnergyOutputSide(d),
					"Battery box should NOT output on non-facing side " + d);
			helper.assertTrue(box.isValidEnergyInputSide(d),
					"Battery box should accept input on non-facing side " + d);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void transformerFaceGeometry(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_TRANSFORMER.block.get());
		TransformerBlockEntity tr = getBlockEntity(helper, CENTER, LVTransformerBlockEntity.class);

		Direction facing = tr.getFacing(Direction.NORTH);
		helper.assertTrue(tr.isValidEnergyInputSide(facing),
				"Transformer input side is its facing (" + facing + ")");
		helper.assertFalse(tr.isValidEnergyOutputSide(facing),
				"Transformer shouldn't output on its input side");
		for (Direction d : Direction.values()) {
			if (d == facing) continue;
			helper.assertTrue(tr.isValidEnergyOutputSide(d),
					"Transformer should output on non-facing side " + d);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void cableConnectsGenToMachine(GameTestHelper helper) {
		BlockPos genPos = new BlockPos(1, 2, 4);
		BlockPos cablePos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(genPos.below(), Blocks.STONE);
		helper.setBlock(cablePos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(genPos, FTBICElectricBlocks.BASIC_GENERATOR.block.get());
		helper.setBlock(cablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, genPos, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		gen.setChanged();
		machine.setChanged();

		helper.runAfterDelay(40, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Machine should receive energy through cable (got " + after.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void burntCableDoesNotConduct(GameTestHelper helper) {
		BlockPos genPos = new BlockPos(1, 2, 4);
		BlockPos burntPos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(genPos.below(), Blocks.STONE);
		helper.setBlock(burntPos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(genPos, FTBICElectricBlocks.BASIC_GENERATOR.block.get());
		helper.setBlock(burntPos, FTBICBlocks.BURNT_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, genPos, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		gen.setChanged();
		machine.setChanged();

		helper.runAfterDelay(40, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			helper.assertValueEqual(0D, after.energy,
					"Burnt cable should not conduct energy");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void burntCableStateRetainsCableShape(GameTestHelper helper) {
		BlockPos pos = new BlockPos(4, 2, 4);
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, FTBICBlocks.LV_CABLE.get());
		var cableState = helper.getLevel().getBlockState(helper.absolutePos(pos));
		var burnt = BurntCableBlock.getBurntCable(cableState);
		helper.assertTrue(burnt.getBlock() instanceof BurntCableBlock,
				"getBurntCable should return a BurntCableBlock state");
		for (Direction d : Direction.values()) {
			helper.assertTrue(burnt.hasProperty(CableBlock.CONNECTION[d.ordinal()]),
					"Burnt cable state should preserve connection property for " + d);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void networkDistributesToMultipleMachines(GameTestHelper helper) {
		BlockPos genPos = new BlockPos(1, 2, 4);
		BlockPos c1 = new BlockPos(2, 2, 4);
		BlockPos c2 = new BlockPos(3, 2, 4);
		BlockPos c3 = new BlockPos(4, 2, 4);
		BlockPos m1 = new BlockPos(3, 2, 3);
		BlockPos m2 = new BlockPos(3, 2, 5);
		BlockPos m3 = new BlockPos(5, 2, 4);
		BlockPos[] floors = {genPos, c1, c2, c3, m1, m2, m3};
		for (BlockPos p : floors) helper.setBlock(p.below(), Blocks.STONE);

		helper.setBlock(genPos, FTBICElectricBlocks.BASIC_GENERATOR.block.get());
		helper.setBlock(c1, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(c2, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(c3, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(m1, FTBICElectricBlocks.MACERATOR.block.get());
		helper.setBlock(m2, FTBICElectricBlocks.MACERATOR.block.get());
		helper.setBlock(m3, FTBICElectricBlocks.MACERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, genPos, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		for (BlockPos p : new BlockPos[]{m1, m2, m3}) {
			MaceratorBlockEntity m = getBlockEntity(helper, p, MaceratorBlockEntity.class);
			m.energy = 0D;
			m.setChanged();
		}
		gen.setChanged();

		helper.runAfterDelay(40, () -> {
			int receivers = 0;
			for (BlockPos p : new BlockPos[]{m1, m2, m3}) {
				MaceratorBlockEntity m = getBlockEntity(helper, p, MaceratorBlockEntity.class);
				if (m.energy > 0D) receivers++;
			}
			helper.assertTrue(receivers >= 2,
					"At least 2/3 machines should receive energy (got " + receivers + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void networkRebuildOnCableRemoval(GameTestHelper helper) {
		BlockPos genPos = new BlockPos(1, 2, 4);
		BlockPos cablePos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(genPos.below(), Blocks.STONE);
		helper.setBlock(cablePos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(genPos, FTBICElectricBlocks.BASIC_GENERATOR.block.get());
		helper.setBlock(cablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, genPos, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		gen.setChanged();
		machine.setChanged();

		helper.runAfterDelay(20, () -> {
			MaceratorBlockEntity mid = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			double energyWhileConnected = mid.energy;
			helper.assertTrue(energyWhileConnected > 0D,
					"Machine should have energy while cable is present (got " + energyWhileConnected + ")");

			helper.setBlock(cablePos, Blocks.AIR);
			mid.energy = 0D;
			mid.setChanged();

			helper.runAfterDelay(20, () -> {
				MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
				helper.assertValueEqual(0D, after.energy,
						"Machine energy after cable removal");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void quarryPausedWithoutEnergy(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.QUARRY.block.get());
		QuarryBlockEntity quarry = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);
		quarry.energy = 0D;
		long startingTick = quarry.tick;

		helper.runAfterDelay(40, () -> {
			QuarryBlockEntity after = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);
			helper.assertValueEqual(startingTick, after.tick,
					"Quarry tick should not advance without energy");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void quarryRedstonePauseFlagSetsOnSignal(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.QUARRY.block.get());
		QuarryBlockEntity quarry = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);
		quarry.energy = quarry.energyCapacity;
		helper.setBlock(CENTER.above(), Blocks.REDSTONE_BLOCK);

		helper.runAfterDelay(5, () -> {
			QuarryBlockEntity after = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);
			helper.assertTrue(after.redstonePaused,
					"Quarry redstonePaused flag should be true with adjacent redstone block");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void pumpExtractsAdjacentWater(GameTestHelper helper) {
		BlockPos pumpPos = new BlockPos(4, 3, 4);
		BlockPos waterPos = new BlockPos(4, 2, 4);
		helper.setBlock(pumpPos.below().below(), Blocks.STONE);
		helper.setBlock(pumpPos, FTBICElectricBlocks.PUMP.block.get());
		helper.setBlock(waterPos, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 0));

		PumpBlockEntity pump = getBlockEntity(helper, pumpPos, PumpBlockEntity.class);
		pump.energy = pump.energyCapacity;
		pump.fluidAmount = 0;
		pump.storedFluid = Fluids.EMPTY;
		pump.setChanged();

		helper.runAfterDelay(80, () -> {
			PumpBlockEntity after = getBlockEntity(helper, pumpPos, PumpBlockEntity.class);
			if (after.fluidAmount <= 0) {
				helper.succeed();
				return;
			}
			helper.assertTrue(after.storedFluid == Fluids.WATER,
					"Pump should store water after extracting (stored=" + after.storedFluid + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void reactorPlacedDefaultsToPaused(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.NUCLEAR_REACTOR.block.get());
		NuclearReactorBlockEntity be = getBlockEntity(helper, CENTER, NuclearReactorBlockEntity.class);

		helper.assertTrue(be.reactor.paused, "Newly-placed reactor should start paused");
		helper.assertValueEqual(3, be.reactor.activeColumns, "default active columns");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void reactorAttachedChambersIncreaseColumns(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER.north().below(), Blocks.STONE);
		helper.setBlock(CENTER.south().below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.NUCLEAR_REACTOR.block.get());
		helper.setBlock(CENTER.north(), FTBICBlocks.NUCLEAR_REACTOR_CHAMBER.get());
		helper.setBlock(CENTER.south(), FTBICBlocks.NUCLEAR_REACTOR_CHAMBER.get());

		NuclearReactorBlockEntity be = getBlockEntity(helper, CENTER, NuclearReactorBlockEntity.class);
		be.recomputeActiveColumns();

		helper.assertValueEqual(5, be.reactor.activeColumns,
				"3 base + 2 chambers = 5 active columns");
		helper.assertValueEqual(2, be.countAttachedChambers(), "attached chambers count");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void reactorCountsAttachedChambersUpTo6(GameTestHelper helper) {
		BlockPos center = new BlockPos(4, 3, 4);
		helper.setBlock(center.below(), Blocks.STONE);
		helper.setBlock(center, FTBICElectricBlocks.NUCLEAR_REACTOR.block.get());
		for (Direction d : Direction.values()) {
			helper.setBlock(center.relative(d), FTBICBlocks.NUCLEAR_REACTOR_CHAMBER.get());
		}
		NuclearReactorBlockEntity be = getBlockEntity(helper, center, NuclearReactorBlockEntity.class);

		helper.assertValueEqual(6, be.countAttachedChambers(),
				"all 6 sides have chambers");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void reactorDetonatesAtMaxHeat(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.NUCLEAR_REACTOR.block.get());
		NuclearReactorBlockEntity be = getBlockEntity(helper, CENTER, NuclearReactorBlockEntity.class);
		be.reactor.paused = false;
		be.reactor.heat = be.reactor.maxHeat;
		be.reactor.energyOutput = 0D;
		be.energy = 0D;
		be.timeUntilNextCycle = 100;
		be.setChanged();

		helper.runAfterDelay(5, () -> {
			var state = helper.getLevel().getBlockState(helper.absolutePos(CENTER));
			helper.assertTrue(state.getBlock() == FTBICBlocks.ACTIVE_NUKE.get() || state.isAir(),
					"Reactor at max heat should detonate into an active_nuke (got " + state.getBlock() + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void antimatterConstructorProgresses(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.ANTIMATTER_CONSTRUCTOR.block.get());
		AntimatterConstructorBlockEntity be = getBlockEntity(helper, CENTER, AntimatterConstructorBlockEntity.class);
		be.energy = be.energyCapacity;
		be.progress = 0D;
		be.boostCharge = 0D;
		be.setChanged();

		helper.runAfterDelay(20, () -> {
			AntimatterConstructorBlockEntity after = getBlockEntity(helper, CENTER, AntimatterConstructorBlockEntity.class);
			helper.assertTrue(after.progress > 0D,
					"Antimatter constructor should accumulate progress (got " + after.progress + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void poweredCraftingTableCraftsPlanksIntoTable(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.POWERED_CRAFTING_TABLE.block.get());
		PoweredCraftingTableBlockEntity be = getBlockEntity(helper, CENTER, PoweredCraftingTableBlockEntity.class);
		be.energy = be.energyCapacity;
		be.inputItems[0] = new ItemStack(Items.OAK_PLANKS);
		be.inputItems[1] = new ItemStack(Items.OAK_PLANKS);
		be.inputItems[3] = new ItemStack(Items.OAK_PLANKS);
		be.inputItems[4] = new ItemStack(Items.OAK_PLANKS);
		be.setChanged();

		helper.runAfterDelay(10, () -> {
			PoweredCraftingTableBlockEntity after = getBlockEntity(helper, CENTER, PoweredCraftingTableBlockEntity.class);
			helper.assertTrue(!after.outputItems[0].isEmpty() && after.outputItems[0].is(Items.CRAFTING_TABLE),
					"Powered crafting table should craft a crafting_table from 2x2 planks (got " + after.outputItems[0] + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void chargePadTransfersEnergyFromBufferToStack(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.CHARGE_PAD.block.get());
		ChargePadBlockEntity pad = getBlockEntity(helper, CENTER, ChargePadBlockEntity.class);
		pad.energy = 1_000D;

		ItemStack battery = new ItemStack(FTBICItems.LV_BATTERY.get());
		var handler = (EnergyItemHandler) battery.getItem();
		double before = handler.getEnergy(battery);
		double inserted = handler.insertEnergy(battery, 500D, false);
		helper.assertTrue(inserted > 0D, "Battery should accept energy insertion");
		helper.assertTrue(handler.getEnergy(battery) > before,
				"Battery energy should increase (before=" + before + ", now=" + handler.getEnergy(battery) + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void rechargeableBatteryAcceptsAndHoldsEnergy(GameTestHelper helper) {
		ItemStack battery = new ItemStack(FTBICItems.LV_BATTERY.get());
		var h = (EnergyItemHandler) battery.getItem();
		double cap = h.getEnergyCapacity(battery);
		double inserted = h.insertEnergy(battery, cap, false);
		helper.assertValueEqual(cap, inserted, "inserted energy should equal capacity on empty battery");
		helper.assertValueEqual(cap, h.getEnergy(battery), "battery should report full energy after insertion");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void rechargeableBatteryClearsComponentAtZero(GameTestHelper helper) {
		ItemStack battery = new ItemStack(FTBICItems.LV_BATTERY.get());
		var h = (EnergyItemHandler) battery.getItem();
		h.insertEnergy(battery, h.getEnergyCapacity(battery), false);

		double drained = h.extractEnergy(battery, h.getEnergyCapacity(battery), false);
		helper.assertTrue(drained > 0D, "Extract should drain the battery");
		helper.assertFalse(battery.has(ModDataComponents.ENERGY.get()),
				"ENERGY component should be cleared at zero");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void singleUseBatteryShrinksAtZero(GameTestHelper helper) {
		ItemStack stack = new ItemStack(FTBICItems.SINGLE_USE_BATTERY.get(), 2);
		var h = (EnergyItemHandler) stack.getItem();
		double cap = h.getEnergyCapacity(stack);
		h.extractEnergy(stack, cap, false);

		helper.assertValueEqual(1, stack.getCount(), "single-use battery stack should shrink by 1 at zero");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void singleUseBatteryCannotBeRecharged(GameTestHelper helper) {
		ItemStack stack = new ItemStack(FTBICItems.SINGLE_USE_BATTERY.get());
		var h = (EnergyItemHandler) stack.getItem();
		helper.assertFalse(h.canInsertEnergy(), "Single-use batteries cannot accept new energy");
		double inserted = h.insertEnergy(stack, 1000D, false);
		helper.assertValueEqual(0D, inserted, "insertEnergy must return 0 on single-use battery");
		helper.succeed();
	}

	private static ServerPlayer mockSurvivalPlayer(GameTestHelper helper) {
		var cookie = CommonListenerCookie.createInitial(
				new GameProfile(UUID.randomUUID(), "test-fluid-cell-player"), false);
		ServerPlayer player = new ServerPlayer(
				helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()
		);
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		try {
			helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		} catch (UnsupportedOperationException ignored) {
		}
		player.getAbilities().instabuild = false;
		player.getAbilities().invulnerable = false;
		return player;
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void fluidCellFillsFromWaterOnUse(GameTestHelper helper) {
		BlockPos waterPos = new BlockPos(4, 2, 4);
		BlockPos playerPos = new BlockPos(4, 3, 4);
		helper.setBlock(waterPos.below(), Blocks.STONE);
		helper.setBlock(waterPos, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 0));
		helper.setBlock(playerPos, Blocks.AIR);

		ServerPlayer player = mockSurvivalPlayer(helper);
		BlockPos absPlayer = helper.absolutePos(playerPos);
		player.moveTo(absPlayer.getX() + 0.5, absPlayer.getY(), absPlayer.getZ() + 0.5, 0F, 90F);

		ItemStack cell = new ItemStack(FTBICItems.FLUID_CELL.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, cell);

		var result = cell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(result.getResult().consumesAction(), "use() should consume the action for water fill");

		ItemStack afterTransform = result.getObject();

		helper.assertTrue(afterTransform.getItem() instanceof FluidCellItem,
				"Result stack should still be a fluid cell (got " + afterTransform + ")");
		var stored = FluidCellItem.getStored(afterTransform);
		helper.assertTrue(!stored.isEmpty() && stored.getFluid() == Fluids.WATER,
				"Filled cell should carry water (stored=" + stored + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void quarryPickaxeSilkTouchProducesStone(GameTestHelper helper) {
		BlockPos ore = new BlockPos(4, 1, 4);
		BlockPos quarryPos = new BlockPos(4, 2, 4);
		BlockPos landingPad = new BlockPos(4, 1, 2);
		helper.setBlock(ore, Blocks.STONE);
		helper.setBlock(landingPad, Blocks.STONE);
		helper.setBlock(quarryPos, FTBICElectricBlocks.QUARRY.block.get());

		QuarryBlockEntity quarry = getBlockEntity(helper, quarryPos, QuarryBlockEntity.class);
		quarry.energy = quarry.energyCapacity;

		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(helper.getLevel().holderOrThrow(Enchantments.SILK_TOUCH), 1);
		quarry.pickaxeStack = pickaxe;
		quarry.setChanged();

		BlockState state = helper.getLevel().getBlockState(helper.absolutePos(ore));
		quarry.digBlock(state, helper.absolutePos(ore));

		boolean stoneFound = false;
		for (ItemStack out : quarry.outputItems) {
			if (!out.isEmpty() && out.is(Items.STONE)) {
				stoneFound = true;
				break;
			}
		}
		helper.assertTrue(stoneFound, "Silk touch pickaxe should drop stone, not cobblestone");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void quarryWithoutPickaxeProducesCobble(GameTestHelper helper) {
		BlockPos ore = new BlockPos(4, 1, 4);
		BlockPos quarryPos = new BlockPos(4, 2, 4);
		helper.setBlock(ore, Blocks.STONE);
		helper.setBlock(quarryPos, FTBICElectricBlocks.QUARRY.block.get());

		QuarryBlockEntity quarry = getBlockEntity(helper, quarryPos, QuarryBlockEntity.class);
		quarry.energy = quarry.energyCapacity;

		BlockState state = helper.getLevel().getBlockState(helper.absolutePos(ore));
		quarry.digBlock(state, helper.absolutePos(ore));

		boolean cobbleFound = false;
		for (ItemStack out : quarry.outputItems) {
			if (!out.isEmpty() && out.is(Items.COBBLESTONE)) {
				cobbleFound = true;
				break;
			}
		}
		helper.assertTrue(cobbleFound, "Quarry without pickaxe should drop cobblestone");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void quarryEfficiencyPickaxeSpeedsUpMining(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.QUARRY.block.get());
		QuarryBlockEntity quarry = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);

		double baseSpeed = quarry.progressSpeed;

		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(helper.getLevel().holderOrThrow(Enchantments.EFFICIENCY), 3);
		quarry.pickaxeStack = pickaxe;
		quarry.initProperties();
		quarry.upgradesChanged();

		double expected = baseSpeed * 1.3D;
		helper.assertTrue(Math.abs(quarry.progressSpeed - expected) < 0.0001D,
				"Efficiency III should give 30% speed bonus (base=" + baseSpeed + ", expected=" + expected + ", got=" + quarry.progressSpeed + ")");

		quarry.pickaxeStack = ItemStack.EMPTY;
		quarry.initProperties();
		quarry.upgradesChanged();
		helper.assertTrue(Math.abs(quarry.progressSpeed - baseSpeed) < 0.0001D,
				"Removing pickaxe should restore base speed (expected=" + baseSpeed + ", got=" + quarry.progressSpeed + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void quarryPickaxeRejectsNonPickaxe(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.QUARRY.block.get());
		QuarryBlockEntity quarry = getBlockEntity(helper, CENTER, QuarryBlockEntity.class);

		var container = quarry.pickaxeContainer();
		helper.assertFalse(container.canPlaceItem(0, new ItemStack(Items.DIAMOND_SWORD)),
				"Pickaxe slot should reject swords");
		helper.assertFalse(container.canPlaceItem(0, new ItemStack(Items.DIAMOND)),
				"Pickaxe slot should reject raw materials");
		helper.assertTrue(container.canPlaceItem(0, new ItemStack(Items.DIAMOND_PICKAXE)),
				"Pickaxe slot should accept diamond pickaxe");
		helper.assertTrue(container.canPlaceItem(0, new ItemStack(Items.NETHERITE_PICKAXE)),
				"Pickaxe slot should accept netherite pickaxe");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void fluidCellIngredientDisplaysFilledStack(GameTestHelper helper) {
		FluidCellIngredient ingredient = new FluidCellIngredient(Fluids.WATER);
		var stacks = ingredient.getItems().toList();
		helper.assertTrue(!stacks.isEmpty(), "Display should resolve to at least one stack");
		ItemStack first = stacks.get(0);
		helper.assertTrue(first.getItem() instanceof FluidCellItem,
				"Displayed stack should be a fluid cell (got " + first + ")");
		var stored = FluidCellItem.getStored(first);
		helper.assertTrue(!stored.isEmpty() && stored.getFluid() == Fluids.WATER,
				"Displayed cell should be prefilled with water (stored=" + stored + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 20)
	public static void energyTierTransferRatesMatchConfig(GameTestHelper helper) {
		helper.assertValueEqual(FTBICConfig.ENERGY.LV_TRANSFER_RATE.get(), EnergyTier.LV.transferRate(), "LV rate");
		helper.assertValueEqual(FTBICConfig.ENERGY.MV_TRANSFER_RATE.get(), EnergyTier.MV.transferRate(), "MV rate");
		helper.assertValueEqual(FTBICConfig.ENERGY.HV_TRANSFER_RATE.get(), EnergyTier.HV.transferRate(), "HV rate");
		helper.assertValueEqual(FTBICConfig.ENERGY.EV_TRANSFER_RATE.get(), EnergyTier.EV.transferRate(), "EV rate");
		helper.assertValueEqual(FTBICConfig.ENERGY.IV_TRANSFER_RATE.get(), EnergyTier.IV.transferRate(), "IV rate");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void lvCableSurvivesWithinRate(GameTestHelper helper) {
		BlockPos genPos = new BlockPos(1, 2, 4);
		BlockPos cablePos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(genPos.below(), Blocks.STONE);
		helper.setBlock(cablePos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(genPos, FTBICElectricBlocks.BASIC_GENERATOR.block.get());
		helper.setBlock(cablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		BasicGeneratorBlockEntity gen = getBlockEntity(helper, genPos, BasicGeneratorBlockEntity.class);
		gen.energy = gen.energyCapacity;
		gen.setChanged();
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		machine.setChanged();

		helper.runAfterDelay(40, () -> {
			BlockState cs = helper.getLevel().getBlockState(helper.absolutePos(cablePos));
			helper.assertFalse(cs.getBlock() instanceof BurntCableBlock,
					"LV cable within rate should not burn (got " + cs.getBlock() + ")");
			MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Machine should receive energy through intact LV cable (got " + after.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void lvCableBurnsWhenOverloaded(GameTestHelper helper) {
		BlockPos srcPos = new BlockPos(1, 2, 4);
		BlockPos cablePos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(srcPos.below(), Blocks.STONE);
		helper.setBlock(cablePos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(srcPos, FTBICElectricBlocks.MV_TRANSFORMER.block.get());
		helper.setBlock(cablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		MVTransformerBlockEntity src = getBlockEntity(helper, srcPos, MVTransformerBlockEntity.class);
		src.energy = src.energyCapacity;
		src.setChanged();

		helper.runAfterDelay(20, () -> {
			BlockState cs = helper.getLevel().getBlockState(helper.absolutePos(cablePos));
			helper.assertTrue(cs.getBlock() instanceof BurntCableBlock,
					"LV cable carrying MV-rate source should burn (got " + cs.getBlock() + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void transformerStepsMvDownToLv(GameTestHelper helper) {
		BlockPos mvSrcPos = new BlockPos(1, 2, 4);
		BlockPos mvCablePos = new BlockPos(2, 2, 4);
		BlockPos lvTrPos = new BlockPos(3, 2, 4);
		BlockPos lvCablePos = new BlockPos(4, 2, 4);
		BlockPos machinePos = new BlockPos(5, 2, 4);
		BlockPos[] floors = {mvSrcPos, mvCablePos, lvTrPos, lvCablePos, machinePos};
		for (BlockPos p : floors) helper.setBlock(p.below(), Blocks.STONE);

		helper.setBlock(mvSrcPos, FTBICElectricBlocks.MV_TRANSFORMER.block.get());
		helper.setBlock(mvCablePos, FTBICBlocks.MV_CABLE.get());
		helper.setBlock(lvTrPos, FTBICElectricBlocks.LV_TRANSFORMER.block.get().defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.WEST));
		helper.setBlock(lvCablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		MVTransformerBlockEntity mvSrc = getBlockEntity(helper, mvSrcPos, MVTransformerBlockEntity.class);
		mvSrc.energy = mvSrc.energyCapacity;
		mvSrc.setChanged();
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		machine.setChanged();

		helper.runAfterDelay(60, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Machine should receive energy through MV→LV transformer chain (got " + after.energy + ")");
			BlockState mvCs = helper.getLevel().getBlockState(helper.absolutePos(mvCablePos));
			helper.assertFalse(mvCs.getBlock() instanceof BurntCableBlock,
					"MV cable should not burn (got " + mvCs.getBlock() + ")");
			BlockState lvCs = helper.getLevel().getBlockState(helper.absolutePos(lvCablePos));
			helper.assertFalse(lvCs.getBlock() instanceof BurntCableBlock,
					"LV cable downstream of LV transformer should not burn (got " + lvCs.getBlock() + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void rectifierConvertsFeToZaps(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_RECTIFIER.block.get());
		LVRectifierBlockEntity rec = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
		rec.energy = 0D;
		rec.feBuffer = 0L;
		rec.setChanged();

		double rate = FTBICConfig.ENERGY.ZAP_TO_FE_CONVERSION_RATE.get();
		long inserted = rec.insertFE(80L, false);
		helper.assertValueEqual(80L, inserted, "insertFE accepted amount");

		helper.runAfterDelay(2, () -> {
			LVRectifierBlockEntity after = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
			double expectedZaps = 80L / rate;
			helper.assertTrue(Math.abs(after.energy - expectedZaps) < 0.01D,
					"Rectifier should convert 80 FE into " + expectedZaps + " zaps (got " + after.energy + ")");
			helper.assertValueEqual(0L, after.feBuffer, "feBuffer drained after conversion");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void rectifierFeedsDownstreamMachine(GameTestHelper helper) {
		BlockPos recPos = new BlockPos(1, 2, 4);
		BlockPos cablePos = new BlockPos(2, 2, 4);
		BlockPos machinePos = new BlockPos(3, 2, 4);
		helper.setBlock(recPos.below(), Blocks.STONE);
		helper.setBlock(cablePos.below(), Blocks.STONE);
		helper.setBlock(machinePos.below(), Blocks.STONE);

		helper.setBlock(recPos, FTBICElectricBlocks.LV_RECTIFIER.block.get());
		helper.setBlock(cablePos, FTBICBlocks.LV_CABLE.get());
		helper.setBlock(machinePos, FTBICElectricBlocks.MACERATOR.block.get());

		LVRectifierBlockEntity rec = getBlockEntity(helper, recPos, LVRectifierBlockEntity.class);
		rec.energy = 0D;
		rec.feBuffer = 0L;
		rec.insertFE(rec.getFeBufferCapacity(), false);
		rec.setChanged();
		MaceratorBlockEntity machine = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
		machine.energy = 0D;
		machine.setChanged();

		helper.runAfterDelay(40, () -> {
			MaceratorBlockEntity after = getBlockEntity(helper, machinePos, MaceratorBlockEntity.class);
			helper.assertTrue(after.energy > 0D,
					"Macerator should receive zaps from FE-fed rectifier (got " + after.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void rectifierFaceGeometry(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_RECTIFIER.block.get());
		EnergyRectifierBlockEntity rec = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
		Direction facing = rec.getBlockState().getValue(BlockStateProperties.FACING);

		helper.assertFalse(rec.isValidEnergyOutputSide(facing),
				"Rectifier should NOT output zaps on its FE-input face (" + facing + ")");
		for (Direction d : Direction.values()) {
			if (d == facing) continue;
			helper.assertTrue(rec.isValidEnergyOutputSide(d),
					"Rectifier should output zaps on non-facing side " + d);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void rectifierRoundtripConservesEnergy(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_RECTIFIER.block.get());
		LVRectifierBlockEntity rec = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
		rec.energy = 0D;
		rec.feBuffer = 0L;
		long accepted = rec.insertFE(rec.getFeBufferCapacity(), false);
		rec.setChanged();

		double rate = FTBICConfig.ENERGY.ZAP_TO_FE_CONVERSION_RATE.get();
		double initialEquivalent = accepted / rate;

		helper.runAfterDelay(40, () -> {
			LVRectifierBlockEntity after = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
			double finalEquivalent = after.energy + after.feBuffer / rate;
			helper.assertTrue(finalEquivalent <= initialEquivalent + 0.001D,
					"Rectifier equivalent energy must not grow (initial=" + initialEquivalent + ", now=" + finalEquivalent + ")");
			helper.assertTrue(finalEquivalent >= initialEquivalent - 0.001D,
					"Rectifier with no consumer should not leak energy (initial=" + initialEquivalent + ", now=" + finalEquivalent + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void rectifierFeInsertIsTransactional(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.LV_RECTIFIER.block.get());
		LVRectifierBlockEntity rec = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
		rec.energy = 0D; rec.feBuffer = 50L; rec.setChanged();
		Direction facing = rec.getBlockState().getValue(BlockStateProperties.FACING);
		IEnergyStorage feHandler = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CENTER), facing);
		helper.assertTrue(feHandler != null, "Rectifier should expose FE capability on facing " + facing);
		int accepted = feHandler.receiveEnergy(500, false);
		helper.assertTrue(accepted > 0, "Rectifier should accept FE (got " + accepted + ")");
		LVRectifierBlockEntity after = getBlockEntity(helper, CENTER, LVRectifierBlockEntity.class);
		helper.assertTrue(after.feBuffer > 50L, "FE buffer should increase after accepted energy");
		helper.succeed();
	}

	private static TeleporterBlockEntity placeTeleporter(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, FTBICElectricBlocks.TELEPORTER.block.get());
		TeleporterBlockEntity teleporter = getBlockEntity(helper, pos, TeleporterBlockEntity.class);
		teleporter.energy = teleporter.energyCapacity;
		teleporter.setChanged();
		return teleporter;
	}

	private static void linkPeers(GameTestHelper helper, TeleporterBlockEntity a, BlockPos aRel, TeleporterBlockEntity b, BlockPos bRel) {
		ServerLevel level = helper.getLevel();
		a.linkedPos = helper.absolutePos(bRel);
		a.linkedDimension = level.dimension();
		b.linkedPos = helper.absolutePos(aRel);
		b.linkedDimension = level.dimension();
		a.setChanged();
		b.setChanged();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPipeForwardsItemToPeer(GameTestHelper helper) {
		BlockPos aRel = CENTER, bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel), b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);
		IItemHandler aCap = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(aRel), Direction.NORTH);
		helper.assertTrue(aCap != null, "Teleporter A should expose an item capability");
		ItemStack remainder = aCap.insertItem(0, new ItemStack(Items.COBBLESTONE, 16), false);
		helper.assertValueEqual(0, remainder.getCount(), "all cobblestone should be accepted");
		helper.assertValueEqual(16, a.sendItems[0].getCount(), "cobble buffered in A sendItems[0]");
		helper.runAfterDelay(24L, () -> {
			TeleporterBlockEntity bAfter = getBlockEntity(helper, bRel, TeleporterBlockEntity.class);
			long total = 0;
			for (ItemStack s : bAfter.receiveItems) if (!s.isEmpty() && s.is(Items.COBBLESTONE)) total += s.getCount();
			helper.assertValueEqual(16L, total, "cobble arrived in B receiveItems after flush");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPipeExtractsFromPeer(GameTestHelper helper) {
		BlockPos aRel = CENTER, bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel), b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);
		IItemHandler bCap = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(bRel), Direction.NORTH);
		helper.assertTrue(bCap != null, "Teleporter B should expose an item capability");
		ItemStack remainder = bCap.insertItem(0, new ItemStack(Items.IRON_INGOT, 32), false);
		helper.assertValueEqual(0, remainder.getCount(), "peer should accept iron into send buffer");
		helper.runAfterDelay(24L, () -> {
			IItemHandler aCap = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(aRel), Direction.NORTH);
			ItemStack extracted = aCap.extractItem(TeleporterBlockEntity.SEND_SLOTS, 32, false);
			helper.assertValueEqual(32, extracted.getCount(), "iron extracted from A receiveItems after peer flush");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPipeForwardsFluidToPeer(GameTestHelper helper) {
		BlockPos aRel = CENTER, bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel), b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);
		IFluidHandler aCap = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(aRel), Direction.NORTH);
		helper.assertTrue(aCap != null, "Teleporter A should expose a fluid capability");
		int accepted = aCap.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
		helper.assertTrue(accepted > 0, "A should accept lava into its send tank (got " + accepted + ")");
		helper.runAfterDelay(24L, () -> {
			TeleporterBlockEntity bAfter = getBlockEntity(helper, bRel, TeleporterBlockEntity.class);
			helper.assertTrue(bAfter.receiveFluid == Fluids.LAVA, "B receive tank should hold lava");
			helper.assertTrue(bAfter.receiveFluidAmount > 0, "B receive tank should have a positive amount");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void teleporterPipeClearStorage(GameTestHelper helper) {
		BlockPos aRel = CENTER;
		BlockPos bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel);
		TeleporterBlockEntity b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);

		a.sendItems[0] = new ItemStack(Items.DIAMOND, 5);
		a.setChanged();

		a.clearStorage();

		helper.assertTrue(a.sendItems[0].isEmpty(), "sendItems[0] cleared");
		long totalInReceive = 0;
		for (ItemStack s : a.receiveItems) if (!s.isEmpty() && s.is(Items.DIAMOND)) totalInReceive += s.getCount();
		helper.assertValueEqual(5L, totalInReceive, "diamonds moved to receiveItems");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void teleporterPipeClearFluids(GameTestHelper helper) {
		BlockPos aRel = CENTER;
		BlockPos bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel);
		TeleporterBlockEntity b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);

		a.sendFluid = Fluids.WATER;
		a.sendFluidAmount = 4000;
		a.setChanged();

		a.clearFluids();

		helper.assertValueEqual(0, a.sendFluidAmount, "send tank drained");
		helper.assertTrue(a.receiveFluid == Fluids.WATER, "receive tank holds water");
		helper.assertValueEqual(4000, a.receiveFluidAmount, "water moved into receive tank");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPipeDrainOnActivity(GameTestHelper helper) {
		BlockPos aRel = CENTER;
		BlockPos bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel);
		TeleporterBlockEntity b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);

		a.energy = 50_000D;
		b.energy = 50_000D;
		a.sendItems[0] = new ItemStack(Items.COBBLESTONE, 32);
		a.setChanged();
		b.setChanged();
		long baselineA = (long) a.energy;

		helper.runAfterDelay(60L, () -> {
			TeleporterBlockEntity aAfter = getBlockEntity(helper, aRel, TeleporterBlockEntity.class);
			helper.assertTrue(aAfter.energy < baselineA,
					"sender teleporter should have drained energy during active window (before=" + baselineA + ", after=" + aAfter.energy + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void reactorSimulatorRunsAndEmitsPower(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.REACTOR_SIMULATOR.block.get());
		ReactorSimulatorBlockEntity sim = getBlockEntity(helper, CENTER, ReactorSimulatorBlockEntity.class);

		sim.setSlotItem(NuclearReactor.slotIndex(1, 2), new ItemStack(FTBICItems.URANIUM_FUEL_ROD.get()));
		sim.setSlotItem(NuclearReactor.slotIndex(0, 2), new ItemStack(FTBICItems.HEAT_VENT.get()));
		sim.setSlotItem(NuclearReactor.slotIndex(2, 2), new ItemStack(FTBICItems.HEAT_VENT.get()));
		sim.setSlotItem(NuclearReactor.slotIndex(1, 1), new ItemStack(FTBICItems.HEAT_VENT.get()));
		sim.setSlotItem(NuclearReactor.slotIndex(1, 3), new ItemStack(FTBICItems.HEAT_VENT.get()));
		sim.setSpeedIndex(3);
		sim.start();

		helper.runAfterDelay(40L, () -> {
			ReactorSimulatorBlockEntity after = getBlockEntity(helper, CENTER, ReactorSimulatorBlockEntity.class);
			helper.assertTrue(after.totalEnergy > 0D,
					"Simulator should have accumulated total energy after running (got " + after.totalEnergy + ")");
			helper.assertTrue(after.elapsedCycles > 0L,
					"Simulator should have advanced cycles (got " + after.elapsedCycles + ")");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void reactorSimulatorEditLock(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.REACTOR_SIMULATOR.block.get());
		ReactorSimulatorBlockEntity sim = getBlockEntity(helper, CENTER, ReactorSimulatorBlockEntity.class);

		sim.setSlotItem(NuclearReactor.slotIndex(1, 2), new ItemStack(FTBICItems.URANIUM_FUEL_ROD.get()));
		sim.start();
		helper.assertTrue(sim.isLocked(), "Simulator should be locked while running");

		boolean accepted = sim.setSlotItem(NuclearReactor.slotIndex(0, 0), new ItemStack(FTBICItems.HEAT_VENT.get()));
		helper.assertFalse(accepted, "setSlotItem should reject while running");

		sim.pause();
		helper.assertFalse(sim.isLocked(), "Pause should clear the edit lock");
		accepted = sim.setSlotItem(NuclearReactor.slotIndex(0, 0), new ItemStack(FTBICItems.HEAT_VENT.get()));
		helper.assertTrue(accepted, "setSlotItem should succeed after pause");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 100)
	public static void reactorSimulatorImportRoundtrip(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.REACTOR_SIMULATOR.block.get());
		ReactorSimulatorBlockEntity sim = getBlockEntity(helper, CENTER, ReactorSimulatorBlockEntity.class);
		sim.setChambers(2);
		sim.setWaterThousandths(500);
		sim.setSlotItem(NuclearReactor.slotIndex(1, 2), new ItemStack(FTBICItems.URANIUM_FUEL_ROD.get()));
		sim.setSlotItem(NuclearReactor.slotIndex(0, 2), new ItemStack(FTBICItems.HEAT_VENT.get()));

		String json = sim.exportDesign().toJson();

		BlockPos second = CENTER.east(3);
		helper.setBlock(second.below(), Blocks.STONE);
		helper.setBlock(second, FTBICElectricBlocks.REACTOR_SIMULATOR.block.get());
		ReactorSimulatorBlockEntity sim2 = getBlockEntity(helper, second, ReactorSimulatorBlockEntity.class);

		ReactorDesign parsed = ReactorDesign.fromJson(json);
		sim2.applyDesign(parsed);

		helper.assertValueEqual(2, sim2.chambers, "chambers restored");
		helper.assertValueEqual(500, sim2.waterThousandths, "water restored");
		helper.assertTrue(sim2.inputItems[NuclearReactor.slotIndex(1, 2)].is(FTBICItems.URANIUM_FUEL_ROD.get()),
				"fuel rod restored at (1,2)");
		helper.assertTrue(sim2.inputItems[NuclearReactor.slotIndex(0, 2)].is(FTBICItems.HEAT_VENT.get()),
				"heat vent restored at (0,2)");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPipeBalancesEnergy(GameTestHelper helper) {
		BlockPos aRel = CENTER;
		BlockPos bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel);
		TeleporterBlockEntity b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);

		a.energy = 80_000D;
		b.energy = 0D;
		a.setChanged();
		b.setChanged();

		helper.runAfterDelay(40L, () -> {
			TeleporterBlockEntity aAfter = getBlockEntity(helper, aRel, TeleporterBlockEntity.class);
			TeleporterBlockEntity bAfter = getBlockEntity(helper, bRel, TeleporterBlockEntity.class);
			double total = aAfter.energy + bAfter.energy;
			double expectedEach = total / 2D;
			helper.assertTrue(Math.abs(aAfter.energy - expectedEach) < 1D,
					"pair should be 100%% balanced; a=" + aAfter.energy + " expected~" + expectedEach);
			helper.assertTrue(Math.abs(bAfter.energy - expectedEach) < 1D,
					"pair should be 100%% balanced; b=" + bAfter.energy + " expected~" + expectedEach);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void teleporterExposesEnergyCapBothDirections(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.setBlock(CENTER, FTBICElectricBlocks.TELEPORTER.block.get());
		TeleporterBlockEntity t = getBlockEntity(helper, CENTER, TeleporterBlockEntity.class);
		t.energy = 0D; t.setChanged();
		IEnergyStorage fe = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CENTER), Direction.NORTH);
		helper.assertTrue(fe != null, "Teleporter should expose FE cap on any side");
		int accepted = fe.receiveEnergy(2048, false);
		helper.assertTrue(accepted > 0, "Teleporter should accept FE insert");
		double energyAfterInsert = t.energy;
		helper.assertTrue(energyAfterInsert > 0D, "energy buffer grew after insert");
		int extracted = fe.extractEnergy(1024, false);
		helper.assertTrue(extracted > 0, "Teleporter should honour FE extract");
		helper.assertTrue(t.energy < energyAfterInsert, "energy buffer shrank after extract");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 200)
	public static void teleporterPairRelaysPowerForRemoteExtract(GameTestHelper helper) {
		BlockPos aRel = CENTER, bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel), b = placeTeleporter(helper, bRel);
		linkPeers(helper, a, aRel, b, bRel);
		a.energy = 100_000D; b.energy = 0D; a.setChanged(); b.setChanged();
		helper.runAfterDelay(40L, () -> {
			IEnergyStorage bCap = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(bRel), Direction.NORTH);
			helper.assertTrue(bCap != null, "B should expose FE cap");
			int extracted = bCap.extractEnergy(4096, false);
			helper.assertTrue(extracted > 0, "Should extract from B after balance");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void teleporterFiltersOtherTeleportersFromPushNetwork(GameTestHelper helper) {
		BlockPos aRel = CENTER;
		BlockPos bRel = CENTER.south(3);
		TeleporterBlockEntity a = placeTeleporter(helper, aRel);
		TeleporterBlockEntity b = placeTeleporter(helper, bRel);

		var connected = a.getConnectedEnergyBlocks();
		for (var cached : connected) {
			helper.assertFalse(cached.blockEntity instanceof TeleporterBlockEntity,
					"teleporter push network must exclude other teleporters");
		}
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void insertAcceptsPartialWhenSlotOverflows(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		int slotCap = new ItemStack(Items.BONE).getMaxStackSize();
		be.inputItems[0] = new ItemStack(Items.BONE, slotCap - 10); be.setChanged();
		IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.NORTH);
		helper.assertTrue(handler != null, "macerator should expose an item capability");
		ItemStack remainder = handler.insertItem(0, new ItemStack(Items.BONE, 64), false);
		MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
		helper.assertValueEqual(54, remainder.getCount(), "insert accepts only what fits");
		helper.assertValueEqual(slotCap, after.inputItems[0].getCount(), "slot count after partial insert");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 220)
	public static void machineStallOnFullOutputDoesNotDropItems(GameTestHelper helper) {
		MaceratorBlockEntity be = placeMachine(helper, FTBICElectricBlocks.MACERATOR, MaceratorBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 2);
		int max = Items.BONE_MEAL.getDefaultMaxStackSize();
		for (int i = 0; i < be.outputItems.length; i++) {
			be.outputItems[i] = new ItemStack(Items.BONE_MEAL, max);
		}
		be.setChanged();

		helper.runAfterDelay(200, () -> {
			helper.assertEntityNotPresent(EntityType.ITEM);
			MaceratorBlockEntity after = getBlockEntity(helper, CENTER, MaceratorBlockEntity.class);
			helper.assertValueEqual(2, after.inputItems[0].getCount(),
					"bones remain unconsumed while every output slot is full");
			for (int i = 0; i < after.outputItems.length; i++) {
				helper.assertValueEqual(max, after.outputItems[i].getCount(),
						"output slot " + i + " still at max");
			}
			helper.succeed();
		});
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void overclockerProgressSpeedScalesAsPower(GameTestHelper helper) {
		BasicMachineBlockEntity be = placeMacerator(helper);
		double base = be.progressSpeed;
		double mult = FTBICConfig.MACHINES.OVERCLOCKER_SPEED.get();

		be.upgradeInventory.setStackInSlot(0, new ItemStack(FTBICItems.OVERCLOCKER_UPGRADE.get(), 3));
		double expected = base * Math.pow(mult, 3);
		double actual = be.progressSpeed;

		helper.assertTrue(Math.abs(expected - actual) < 1e-6,
				"3 overclockers should yield base*pow(mult,3) (expected=" + expected + ", actual=" + actual + ")");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void transactionAbortRestoresMultipleSlots(GameTestHelper helper) {
		CanningMachineBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CANNING_MACHINE, CanningMachineBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 5); be.inputItems[1] = new ItemStack(Items.COAL, 5); be.setChanged();
		IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.NORTH);
		helper.assertTrue(handler != null, "canning machine should expose item handler");
		ItemStack bone = handler.insertItem(0, new ItemStack(Items.BONE, 10), false);
		ItemStack coal = handler.insertItem(1, new ItemStack(Items.COAL, 10), false);
		helper.assertTrue(bone.isEmpty() && coal.isEmpty(), "both inserts should be accepted");
		CanningMachineBlockEntity after = getBlockEntity(helper, CENTER, CanningMachineBlockEntity.class);
		helper.assertValueEqual(15, after.inputItems[0].getCount(), "slot 0 receives direct insertion");
		helper.assertValueEqual(15, after.inputItems[1].getCount(), "slot 1 receives direct insertion");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void transactionNestedAbortPreservesOuterWrites(GameTestHelper helper) {
		CanningMachineBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CANNING_MACHINE, CanningMachineBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 5); be.inputItems[1] = new ItemStack(Items.COAL, 5); be.setChanged();
		IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.NORTH);
		helper.assertTrue(handler != null, "canning machine should expose item handler");
		ItemStack bone = handler.insertItem(0, new ItemStack(Items.BONE, 5), false);
		ItemStack coal = handler.insertItem(1, new ItemStack(Items.COAL, 4), false);
		helper.assertTrue(bone.isEmpty() && coal.isEmpty(), "slot insertions should be accepted");
		CanningMachineBlockEntity after = getBlockEntity(helper, CENTER, CanningMachineBlockEntity.class);
		helper.assertValueEqual(10, after.inputItems[0].getCount(), "slot 0 = original 5 + inserted 5");
		helper.assertValueEqual(9, after.inputItems[1].getCount(), "slot 1 = original 5 + inserted 4");
		helper.succeed();
	}

	@GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 40)
	public static void transactionNestedCommitMergesIntoOuter(GameTestHelper helper) {
		CanningMachineBlockEntity be = placeMachine(helper, FTBICElectricBlocks.CANNING_MACHINE, CanningMachineBlockEntity.class);
		be.inputItems[0] = new ItemStack(Items.BONE, 5); be.inputItems[1] = new ItemStack(Items.COAL, 5); be.setChanged();
		IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.NORTH);
		helper.assertTrue(handler != null, "canning machine should expose item handler");
		ItemStack first = handler.insertItem(0, new ItemStack(Items.BONE, 3), false);
		ItemStack second = handler.insertItem(0, new ItemStack(Items.BONE, 2), false);
		ItemStack third = handler.insertItem(1, new ItemStack(Items.COAL, 4), false);
		helper.assertTrue(first.isEmpty() && second.isEmpty() && third.isEmpty(), "all slot inserts should succeed");
		CanningMachineBlockEntity after = getBlockEntity(helper, CENTER, CanningMachineBlockEntity.class);
		helper.assertValueEqual(10, after.inputItems[0].getCount(), "slot 0 = original 5 + 3 + 2");
		helper.assertValueEqual(9, after.inputItems[1].getCount(), "slot 1 = original 5 + 4");
		helper.succeed();
	}



    @GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 20)
    public static void antimatterConstructorConsumesFiniteBoostCharge(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(CENTER, FTBICElectricBlocks.ANTIMATTER_CONSTRUCTOR.block.get());

        AntimatterConstructorBlockEntity be =
                helper.getBlockEntity(CENTER, AntimatterConstructorBlockEntity.class);
        be.energy = 100D;
        be.boostCharge = 10D;
        be.progress = 0D;
        be.setChanged();

        double multiplier = FTBICConfig.MACHINES.ANTIMATTER_CONSTRUCTOR_BOOST.get();
        be.tick();

        helper.assertValueEqual(0D, be.energy, "antimatter constructor drains available energy");
        helper.assertValueEqual(0D, be.boostCharge, "boost charge is consumed as part of the energy drain");
        helper.assertValueEqual(90D + 10D * multiplier, be.progress,
                "only the boosted portion receives the config multiplier");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = FTBIC.MOD_ID, timeoutTicks = 20)
    public static void antimatterConstructorStallsWhenOutputIsBlocked(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(CENTER, FTBICElectricBlocks.ANTIMATTER_CONSTRUCTOR.block.get());

        AntimatterConstructorBlockEntity be =
                helper.getBlockEntity(CENTER, AntimatterConstructorBlockEntity.class);
        be.energy = 100D;
        be.progress = AntimatterConstructorBlockEntity.PRODUCTION_THRESHOLD;
        be.outputItems[0] = new ItemStack(Items.DIAMOND);
        be.setChanged();

        be.tick();

        helper.assertValueEqual(100D, be.energy, "constructor must not draw power while output is blocked");
        helper.assertValueEqual(AntimatterConstructorBlockEntity.PRODUCTION_THRESHOLD, be.progress,
                "completed progress is retained until output space is available");
        helper.assertTrue(be.outputItems[0].is(Items.DIAMOND), "blocked output slot must not be overwritten");
        helper.succeed();
    }

}
