package dev.ftb.mods.ftbic.block.entity.machine;

import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.item.reactor.FuelRodItem;
import dev.ftb.mods.ftbic.item.reactor.NuclearReactor;
import dev.ftb.mods.ftbic.item.reactor.ReactorItem;
import dev.ftb.mods.ftbic.screen.ReactorSimulatorMenu;
import dev.ftb.mods.ftbic.util.ReactorDesign;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;

public class ReactorSimulatorBlockEntity extends ElectricBlockEntityRef {
	public static final byte VERDICT_UNKNOWN = 0;
	public static final byte VERDICT_STABLE = 1;
	public static final byte VERDICT_UNSTABLE = 2;

	public static final int[] SPEED_CYCLES_PER_TICK = {1, 5, 25, 50};
	public static final int[] SPEED_LABELS = {20, 100, 500, 1000};

	public final NuclearReactor simReactor;

	public boolean running;
	public boolean paused;
	public int speedIndex = 0;
	public int chambers = 0;
	public int waterThousandths = 0;

	public double totalEnergy;
	public long elapsedCycles;
	public int peakHeat;
	public double lastEnergyOutput;

	public byte verdict = VERDICT_UNKNOWN;
	public long unstableCycle = -1L;

	private volatile boolean analyzeInProgress = false;

	public ReactorSimulatorBlockEntity(BlockPos pos, BlockState state) {
		super(FTBICElectricBlocks.REACTOR_SIMULATOR, pos, state);
		simReactor = new NuclearReactor(inputItems);
		simReactor.activeColumns = 3;
		simReactor.simulation = true;
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv) {
		return new ReactorSimulatorMenu(id, inv, this);
	}

	public boolean isLocked() {
		return running && !paused;
	}

	public int getActiveColumns() {
		return Math.max(3, Math.min(NuclearReactor.MAX_COLUMNS, 3 + chambers));
	}

	public double getWaterFactor() {
		return Math.max(0D, Math.min(1D, waterThousandths / 1000D));
	}

	public double getEnvCoolingMultiplier() {
		double max = FTBICConfig.NUCLEAR.WATER_COOLING_MULTIPLIER.get();
		if (max <= 1D) return 1D;
		return 1D + getWaterFactor() * (max - 1D);
	}

	public void setChambers(int value) {
		if (isLocked()) return;
		int clamped = Math.max(0, Math.min(6, value));
		if (clamped == chambers) return;
		if (clamped < chambers) ejectFromColumns(3 + clamped, 3 + chambers);
		chambers = clamped;
		simReactor.activeColumns = getActiveColumns();
		verdict = VERDICT_UNKNOWN;
		setChanged();
	}

	public void setWaterThousandths(int value) {
		if (isLocked()) return;
		int clamped = Math.max(0, Math.min(1000, value));
		if (clamped == waterThousandths) return;
		waterThousandths = clamped;
		verdict = VERDICT_UNKNOWN;
		setChanged();
	}

	public void setSpeedIndex(int value) {
		int clamped = Math.max(0, Math.min(SPEED_CYCLES_PER_TICK.length - 1, value));
		if (clamped == speedIndex) return;
		speedIndex = clamped;
		setChanged();
	}

	public void start() {
		if (running && !paused) return;
		if (running && paused) {
			paused = false;
			setChanged();
			return;
		}
		if (!hasAnyFuelRod()) return;
		running = true;
		paused = false;
		simReactor.activeColumns = getActiveColumns();
		simReactor.envCoolingMultiplier = getEnvCoolingMultiplier();
		simReactor.simulation = true;
		simReactor.paused = false;
		simReactor.heat = 0;
		totalEnergy = 0D;
		elapsedCycles = 0L;
		peakHeat = 0;
		lastEnergyOutput = 0D;
		setChanged();
	}

	private boolean hasAnyFuelRod() {
		for (ItemStack s : inputItems) {
			if (!s.isEmpty() && s.getItem() instanceof FuelRodItem) return true;
		}
		return false;
	}

	public void pause() {
		if (!running) return;
		paused = true;
		setChanged();
	}

	public void reset() {
		running = false;
		paused = false;
		Arrays.fill(inputItems, ItemStack.EMPTY);
		totalEnergy = 0D;
		elapsedCycles = 0L;
		peakHeat = 0;
		lastEnergyOutput = 0D;
		simReactor.heat = 0;
		simReactor.energyOutput = 0D;
		verdict = VERDICT_UNKNOWN;
		unstableCycle = -1L;
		setChanged();
	}

	public void restart() {
		running = true;
		paused = false;
		simReactor.heat = 0;
		simReactor.energyOutput = 0D;
		simReactor.paused = false;
		simReactor.simulation = true;
		simReactor.activeColumns = getActiveColumns();
		simReactor.envCoolingMultiplier = getEnvCoolingMultiplier();
		totalEnergy = 0D;
		elapsedCycles = 0L;
		peakHeat = 0;
		lastEnergyOutput = 0D;
		for (int i = 0; i < inputItems.length; i++) {
			ItemStack s = inputItems[i];
			if (!s.isEmpty() && s.isDamageableItem()) {
				ItemStack fresh = s.copy();
				fresh.setDamageValue(0);
				inputItems[i] = fresh;
			}
		}
		setChanged();
	}

	public boolean setSlotItem(int slot, ItemStack stack) {
		if (isLocked()) return false;
		if (slot < 0 || slot >= inputItems.length) return false;
		int col = slot % NuclearReactor.MAX_COLUMNS;
		int row = slot / NuclearReactor.MAX_COLUMNS;
		if (row >= NuclearReactor.ROWS || col >= getActiveColumns()) return false;
		if (!stack.isEmpty() && !(stack.getItem() instanceof ReactorItem)) return false;
		inputItems[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		verdict = VERDICT_UNKNOWN;
		setChanged();
		return true;
	}

	public void clearSlot(int slot) {
		setSlotItem(slot, ItemStack.EMPTY);
	}

	public void runStabilityCheck() {
		if (analyzeInProgress) return;
		int longestLife = 0;
		for (ItemStack s : inputItems) {
			if (!s.isEmpty() && s.getItem() instanceof FuelRodItem) {
				longestLife = Math.max(longestLife, s.getMaxDamage());
			}
		}
		if (longestLife <= 0) {
			verdict = VERDICT_STABLE;
			unstableCycle = -1L;
			setChanged();
			return;
		}

		ItemStack[] clone = new ItemStack[inputItems.length];
		for (int i = 0; i < inputItems.length; i++) clone[i] = inputItems[i].copy();
		int activeCols = getActiveColumns();
		double envCool = getEnvCoolingMultiplier();
		long cap = Math.min(longestLife, 20_000L);

		analyzeInProgress = true;
		Util.backgroundExecutor().execute(() -> {
			NuclearReactor copy = new NuclearReactor(clone);
			copy.activeColumns = activeCols;
			copy.envCoolingMultiplier = envCool;
			copy.simulation = true;
			copy.paused = false;
			long failedAt = -1L;
			for (long cycle = 0; cycle < cap; cycle++) {
				boolean stop = copy.tick();
				if (copy.heat >= copy.maxHeat) {
					failedAt = cycle;
					break;
				}
				if (stop) break;
			}
			final long result = failedAt;
			if (level instanceof ServerLevel sl) {
				sl.getServer().execute(() -> {
					analyzeInProgress = false;
					if (result >= 0L) {
						verdict = VERDICT_UNSTABLE;
						unstableCycle = result;
					} else {
						verdict = VERDICT_STABLE;
						unstableCycle = -1L;
					}
					setChanged();
				});
			} else {
				analyzeInProgress = false;
			}
		});
	}

	public ReactorDesign exportDesign() {
		return ReactorDesign.fromReactor(chambers, getWaterFactor(), inputItems);
	}

	public boolean applyDesign(ReactorDesign design) {
		if (isLocked()) return false;
		reset();
		chambers = Math.max(0, Math.min(6, design.chambers()));
		waterThousandths = Math.max(0, Math.min(1000, (int) Math.round(design.water() * 1000D)));
		simReactor.activeColumns = getActiveColumns();
		design.applyToInventory(inputItems, getActiveColumns());
		setChanged();
		return true;
	}

	private void ejectFromColumns(int fromCol, int toColExclusive) {
		for (int y = 0; y < NuclearReactor.ROWS; y++) {
			for (int x = fromCol; x < toColExclusive; x++) {
				inputItems[NuclearReactor.slotIndex(x, y)] = ItemStack.EMPTY;
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide()) return;
		if (!running || paused) return;

		simReactor.activeColumns = getActiveColumns();
		simReactor.envCoolingMultiplier = getEnvCoolingMultiplier();
		simReactor.simulation = true;
		simReactor.paused = false;

		int cyclesThisTick = SPEED_CYCLES_PER_TICK[speedIndex];
		for (int i = 0; i < cyclesThisTick; i++) {
			boolean stop = simReactor.tick();
			elapsedCycles++;
			if (simReactor.energyOutput > 0D) {
				totalEnergy += simReactor.energyOutput;
			}
			if (simReactor.heat > peakHeat) peakHeat = simReactor.heat;
			lastEnergyOutput = simReactor.energyOutput;
			if (stop || simReactor.heat >= simReactor.maxHeat) {
				running = false;
				break;
			}
		}
		setChanged();
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		if (isLocked()) return false;
		if (slot < 0 || slot >= inputItems.length) return false;
		int col = slot % NuclearReactor.MAX_COLUMNS;
		int row = slot / NuclearReactor.MAX_COLUMNS;
		if (row >= NuclearReactor.ROWS || col >= getActiveColumns()) return false;
		return stack.isEmpty() || stack.getItem() instanceof ReactorItem;
	}

	@Override
	public boolean isSlotExtractable(int slot) {
		return !isLocked();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (running) tag.putBoolean("Running", true);
		if (paused) tag.putBoolean("Paused", true);
		if (speedIndex != 0) tag.putInt("Speed", speedIndex);
		if (chambers != 0) tag.putInt("Chambers", chambers);
		if (waterThousandths != 0) tag.putInt("WaterT", waterThousandths);
		if (totalEnergy != 0D) tag.putDouble("TotalEnergy", totalEnergy);
		if (elapsedCycles != 0L) tag.putLong("ElapsedCycles", elapsedCycles);
		if (peakHeat != 0) tag.putInt("PeakHeat", peakHeat);
		if (lastEnergyOutput != 0D) tag.putDouble("LastEnergy", lastEnergyOutput);
		if (verdict != VERDICT_UNKNOWN) tag.putByte("Verdict", verdict);
		if (unstableCycle >= 0L) tag.putLong("UnstableCycle", unstableCycle);
		if (simReactor.heat != 0) tag.putInt("SimHeat", simReactor.heat);
		if (simReactor.energyOutput != 0D) tag.putDouble("SimOutput", simReactor.energyOutput);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		running = tag.getBoolean("Running");
		paused = tag.getBoolean("Paused");
		speedIndex = Math.max(0, Math.min(SPEED_CYCLES_PER_TICK.length - 1, tag.getInt("Speed")));
		chambers = Math.max(0, Math.min(6, tag.getInt("Chambers")));
		waterThousandths = Math.max(0, Math.min(1000, tag.getInt("WaterT")));
		totalEnergy = tag.getDouble("TotalEnergy");
		elapsedCycles = tag.getLong("ElapsedCycles");
		peakHeat = tag.getInt("PeakHeat");
		lastEnergyOutput = tag.getDouble("LastEnergy");
		verdict = tag.contains("Verdict") ? tag.getByte("Verdict") : VERDICT_UNKNOWN;
		unstableCycle = tag.contains("UnstableCycle") ? tag.getLong("UnstableCycle") : -1L;
		simReactor.heat = tag.getInt("SimHeat");
		simReactor.energyOutput = tag.getDouble("SimOutput");
		simReactor.activeColumns = getActiveColumns();
		simReactor.simulation = true;
	}
}
